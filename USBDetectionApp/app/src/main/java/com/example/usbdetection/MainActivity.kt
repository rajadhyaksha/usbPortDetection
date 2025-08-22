package com.example.usbdetection

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * Refactored MainActivity using modular architecture
 * Much cleaner and easier to understand - each responsibility is separated
 */
class MainActivity : AppCompatActivity(), UsbDeviceManager.DeviceEventListener {
    
    // UI Components
    private lateinit var tvDeviceInfo: TextView
    private lateinit var tvPortStatus: TextView
    private lateinit var btnSendCommand: Button
    private lateinit var btnCheckPorts: Button
    
    // Core manager - handles all USB operations
    private lateinit var usbDeviceManager: UsbDeviceManager
    private lateinit var usbReceiver: UsbBroadcastReceiver
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        initializeUI()
        initializeUsbManager()
        setupEventHandlers()
        
        // Check for devices already connected
        checkConnectedDevices()
        handleIntent(intent)
    }
    
    /**
     * Initialize UI components
     */
    private fun initializeUI() {
        tvDeviceInfo = findViewById(R.id.tvDeviceInfo)
        tvPortStatus = findViewById(R.id.tvPortStatus)
        btnSendCommand = findViewById(R.id.btnSendCommand)
        btnCheckPorts = findViewById(R.id.btnCheckPorts)
    }
    
    /**
     * Initialize USB device manager
     */
    private fun initializeUsbManager() {
        usbDeviceManager = UsbDeviceManager(this)
        usbDeviceManager.setEventListener(this)
        usbReceiver = UsbBroadcastReceiver()
    }
    
    /**
     * Setup button click handlers
     */
    private fun setupEventHandlers() {
        btnCheckPorts.setOnClickListener {
            val portsInfo = usbDeviceManager.getAllPortsInfo()
            updatePortStatus(portsInfo)
        }
        
        btnSendCommand.setOnClickListener {
            sendTestCommand()
        }
    }
    
    /**
     * Check for devices that are already connected
     */
    private fun checkConnectedDevices() {
        val devices = usbDeviceManager.getConnectedDevices()
        if (devices.isNotEmpty()) {
            devices.values.forEach { device ->
                usbDeviceManager.handleDeviceAttached(device)
            }
        } else {
            updatePortStatus("No USB devices connected")
            hideDeviceInfo()
        }
    }
    
    /**
     * Send a test command to the first available device
     */
    private fun sendTestCommand() {
        val devices = usbDeviceManager.getConnectedDevices()
        if (devices.isEmpty()) {
            updatePortStatus("No devices available for communication")
            return
        }
        
        val device = devices.values.first()
        
        // First validate the device is ready
        val validation = usbDeviceManager.validateDeviceCommunication(device)
        if (!validation.success) {
            updatePortStatus(validation.message)
            return
        }
        
        // Send the test command
        val result = usbDeviceManager.sendCommand(device, "Hello Device!")
        updatePortStatus(result.message)
    }
    
    /**
     * Update port status display
     */
    private fun updatePortStatus(message: String) {
        tvPortStatus.text = "Port Status: $message"
    }
    
    /**
     * Show device information
     */
    private fun showDeviceInfo(device: UsbDevice) {
        val deviceInfo = usbDeviceManager.getDeviceInfo(device)
        tvDeviceInfo.text = deviceInfo
        tvDeviceInfo.visibility = TextView.VISIBLE
    }
    
    /**
     * Hide device information
     */
    private fun hideDeviceInfo() {
        tvDeviceInfo.visibility = TextView.GONE
    }
    
    override fun onResume() {
        super.onResume()
        val filter = IntentFilter().apply {
            addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
            addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            addAction(UsbConstants.ACTION_USB_PERMISSION)
        }
        ContextCompat.registerReceiver(this, usbReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
    
    override fun onPause() {
        super.onPause()
        unregisterReceiver(usbReceiver)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Clean up all resources
        usbDeviceManager.cleanup()
    }
    
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIntent(it) }
    }
    
    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                val device = getParcelableExtraCompat<UsbDevice>(intent, UsbManager.EXTRA_DEVICE)
                device?.let { usbDeviceManager.handleDeviceAttached(it) }
            }
            UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                val device = getParcelableExtraCompat<UsbDevice>(intent, UsbManager.EXTRA_DEVICE)
                device?.let { usbDeviceManager.handleDeviceDetached(it) }
            }
        }
    }
    
    // Device Event Listener Implementation - these methods are called by UsbDeviceManager
    
    override fun onDeviceConnected(device: UsbDevice, connectionEstablished: Boolean) {
        runOnUiThread {
            showDeviceInfo(device)
            if (connectionEstablished) {
                val portInfo = usbDeviceManager.getPortInfo(device)
                updatePortStatus(portInfo)
            }
        }
    }
    
    override fun onDeviceDisconnected(device: UsbDevice) {
        runOnUiThread {
            hideDeviceInfo()
            updatePortStatus("Device disconnected - ports unavailable")
        }
    }
    
    override fun onPermissionGranted(device: UsbDevice) {
        runOnUiThread {
            updatePortStatus("Permission granted for ${device.deviceName}. Establishing connection...")
        }
    }
    
    override fun onPermissionDenied(device: UsbDevice) {
        runOnUiThread {
            updatePortStatus("Permission denied for ${device.deviceName}")
        }
    }
    
    override fun onError(message: String) {
        runOnUiThread {
            updatePortStatus("Error: $message")
        }
    }
    
    /**
     * Broadcast receiver for USB events - now much simpler!
     */
    inner class UsbBroadcastReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                    val device = getParcelableExtraCompat<UsbDevice>(intent, UsbManager.EXTRA_DEVICE)
                    device?.let { usbDeviceManager.handleDeviceAttached(it) }
                }
                UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                    val device = getParcelableExtraCompat<UsbDevice>(intent, UsbManager.EXTRA_DEVICE)
                    device?.let { usbDeviceManager.handleDeviceDetached(it) }
                }
                UsbConstants.ACTION_USB_PERMISSION -> {
                    val device = getParcelableExtraCompat<UsbDevice>(intent, UsbManager.EXTRA_DEVICE)
                    val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                    device?.let { usbDeviceManager.handlePermissionResult(it, granted) }
                }
            }
        }
    }
    
    /**
     * Helper function to handle deprecated getParcelableExtra
     */
    @Suppress("DEPRECATION")
    private inline fun <reified T : android.os.Parcelable> getParcelableExtraCompat(
        intent: Intent,
        key: String
    ): T? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(key, T::class.java)
        } else {
            intent.getParcelableExtra(key)
        }
    }
}