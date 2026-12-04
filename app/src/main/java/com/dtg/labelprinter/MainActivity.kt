package com.dtg.labelprinter

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import java.util.UUID

class MainActivity : Activity() {
    private val spp = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private var printerAddress: String? = null
    private lateinit var input: EditText
    private lateinit var preview: TextView
    private val sample = """29/11/2025
24, Name: Sin Rachna
Tel: 012204233
Address: ជន្លូង សៀមរាប, ខេត្តសៀមរាប/ Siem Reap
Items: 3 cans Aquamil
Product: 800g
COD: 352000KHR
J&T shipping"""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18,18,18,18) }
        root.addView(TextView(this).apply { text = "DTG LABEL PRINTER\nBluetooth • 74 × 80 mm"; textSize = 21f; gravity = Gravity.CENTER })
        root.addView(Button(this).apply { text = "ជ្រើសរើស Bluetooth Printer"; setOnClickListener { choosePrinter() } })
        input = EditText(this).apply { hint = "Paste អត្ថបទបញ្ជាទិញនៅទីនេះ"; minLines = 7; gravity = Gravity.TOP; setText(sample) }
        root.addView(input, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "មើល Preview"; setOnClickListener { preview.text = formatLabel(input.text.toString()) } })
        preview = TextView(this).apply { textSize = 15f; setPadding(10,10,10,10); text = formatLabel(sample) }
        root.addView(ScrollView(this).apply { addView(preview) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "PRINT"; setOnClickListener { printLabel() } })
        setContentView(root)
    }

    private fun choosePrinter() {
        val adapter = BluetoothAdapter.getDefaultAdapter() ?: run { toast("មិនមាន Bluetooth"); return }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), 10); return
        }
        val devices = adapter.bondedDevices.toList()
        if (devices.isEmpty()) { toast("សូម Pair ម៉ាស៊ីនក្នុង Settings > Bluetooth ជាមុន"); return }
        AlertDialog.Builder(this).setTitle("ជ្រើសរើសម៉ាស៊ីនព្រីន")
            .setItems(devices.map { "${it.name ?: "Bluetooth"} (${it.address})" }.toTypedArray()) { _, i -> printerAddress = devices[i].address; toast("បានជ្រើស ${devices[i].name}") }.show()
    }

    private fun formatLabel(src: String): String {
        val lines = src.lines()
        fun field(key: String) = lines.firstOrNull { it.trim().startsWith(key, true) }?.substringAfter(":")?.trim().orEmpty()
        val date = lines.firstOrNull().orEmpty()
        val code = lines.firstOrNull { it.contains(", Name:", true) }?.substringBefore(",")?.trim().orEmpty()
        return "J&T SHIPPING\n------------------------------\nកាលបរិច្ឆេទ: $date\nលេខកូដ: $code\nឈ្មោះ: ${field("Name")}\nទូរស័ព្ទ: ${field("Tel")}\nអាសយដ្ឋាន: ${field("Address")}\nទំនិញ: ${field("Items")}\nទម្ងន់: ${field("Product")}\n------------------------------\nCOD: ${field("COD")}\n------------------------------"
    }

    private fun printLabel() {
        val address = printerAddress ?: run { toast("សូមជ្រើសរើស Bluetooth Printer ជាមុន"); return }
        Thread {
            try {
                val adapter = BluetoothAdapter.getDefaultAdapter()
                val socket: BluetoothSocket = adapter.getRemoteDevice(address).createRfcommSocketToServiceRecord(spp)
                adapter.cancelDiscovery(); socket.connect()
                val out = socket.outputStream
                out.write(byteArrayOf(0x1B, 0x40))
                out.write(formatLabel(input.text.toString()).toByteArray(Charsets.UTF_8))
                out.write("\n\n\n".toByteArray())
                out.flush(); socket.close()
                runOnUiThread { toast("បានផ្ញើទិន្នន័យទៅម៉ាស៊ីនព្រីន") }
            } catch (e: Exception) { runOnUiThread { toast("ព្រីនមិនបាន៖ ${e.message}") } }
        }.start()
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
