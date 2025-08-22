package com.example.usbdetection

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusTextView: TextView
    private lateinit var btnCheckPorts: Button
    private lateinit var usbManager: UsbManager

    companion object {
        private const val TAG = "USBDetection"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        statusTextView = findViewById(R.id.tvPortStatus)
        btnCheckPorts = findViewById(R.id.btnCheckPorts)
        usbManager = getSystemService(USB_SERVICE) as UsbManager
        
        btnCheckPorts.setOnClickListener {
            checkUsbDevices()
        }
        
        checkUsbDevices()
    }

    private fun checkUsbDevices() {
        val deviceList = usbManager.deviceList
        
        if (deviceList.isEmpty()) {
            statusTextView.text = "No USB devices found"
            Log.d(TAG, "No USB devices found")
            return
        }

        val deviceInfo = StringBuilder()
        deviceInfo.append("Found ${deviceList.size} USB device(s):\n")
        
        for (device in deviceList.values) {
            deviceInfo.append("\n• Device: ${device.deviceName}")
            deviceInfo.append("\n  Vendor ID: ${device.vendorId}")
            deviceInfo.append("\n  Product ID: ${device.productId}")
            deviceInfo.append("\n  Interfaces: ${device.interfaceCount}")
            
            if (usbManager.hasPermission(device)) {
                deviceInfo.append("\n  Status: Permission granted")
                sendTestCommand(device)
            } else {
                deviceInfo.append("\n  Status: No permission")
            }
            deviceInfo.append("\n")
        }
        
        statusTextView.text = deviceInfo.toString()
        Log.d(TAG, deviceInfo.toString())
    }

    private fun sendTestCommand(device: UsbDevice) {
        val connection = usbManager.openDevice(device)
        if (connection == null) {
            Log.d(TAG, "Cannot open device: ${device.deviceName}")
            return
        }

        try {
            if (device.interfaceCount > 0) {
                val intf = device.getInterface(0)
                if (connection.claimInterface(intf, true)) {
                    if (intf.endpointCount > 0) {
                        val endpoint = intf.getEndpoint(0)
                        val testCommand = byteArrayOf(0x01, 0x02, 0x03)
                        val result = connection.bulkTransfer(endpoint, testCommand, testCommand.size, 1000)
                        Log.d(TAG, "Test command result for ${device.deviceName}: $result")
                    }
                    connection.releaseInterface(intf)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error testing device ${device.deviceName}: ${e.message}")
        } finally {
            connection.close()
        }
    }
}
