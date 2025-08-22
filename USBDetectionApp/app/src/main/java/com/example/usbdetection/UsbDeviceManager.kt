package com.example.usbdetection

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import java.util.concurrent.ConcurrentHashMap

/**
 * Central manager for USB device operations
 * Handles device connections, permissions, and lifecycle management
 */
class UsbDeviceManager(private val context: Context) {
    
    private val usbManager: UsbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val deviceConnections = ConcurrentHashMap<String, UsbDeviceConnection>()
    private val deviceDetector = AndroidDeviceDetector()
    private val portAnalyzer = UsbPortAnalyzer()
    private val communicator = UsbCommunicator()
    
    /**
     * Interface for device event callbacks
     */
    interface DeviceEventListener {
        fun onDeviceConnected(device: UsbDevice, connectionEstablished: Boolean)
        fun onDeviceDisconnected(device: UsbDevice)
        fun onPermissionGranted(device: UsbDevice)
        fun onPermissionDenied(device: UsbDevice)
        fun onError(message: String)
    }
    
    private var eventListener: DeviceEventListener? = null
    
    /**
     * Sets the event listener for device events
     */
    fun setEventListener(listener: DeviceEventListener) {
        this.eventListener = listener
    }
    
    /**
     * Gets all connected USB devices
     */
    fun getConnectedDevices(): Map<String, UsbDevice> {
        return usbManager.deviceList
    }
    
    /**
     * Checks if a device is connected and has permission
     */
    fun isDeviceReady(device: UsbDevice): Boolean {
        return usbManager.hasPermission(device) && deviceConnections.containsKey(device.deviceName)
    }
    
    /**
     * Requests USB permission for a device
     */
    fun requestPermission(device: UsbDevice) {
        if (usbManager.hasPermission(device)) {
            establishConnection(device)
            return
        }
        
        val permissionIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(UsbConstants.ACTION_USB_PERMISSION),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        usbManager.requestPermission(device, permissionIntent)
    }
    
    /**
     * Establishes a connection to a USB device
     */
    fun establishConnection(device: UsbDevice): Boolean {
        try {
            if (!usbManager.hasPermission(device)) {
                eventListener?.onError("USB permission not granted for ${device.deviceName}")
                return false
            }
            
            val connection = usbManager.openDevice(device)
            if (connection != null) {
                deviceConnections[device.deviceName] = connection
                eventListener?.onDeviceConnected(device, true)
                return true
            } else {
                eventListener?.onError("Failed to establish connection with ${device.deviceName}")
                return false
            }
        } catch (e: SecurityException) {
            eventListener?.onError("Security exception: ${e.message}")
            return false
        } catch (e: Exception) {
            eventListener?.onError("Connection error: ${e.message}")
            return false
        }
    }
    
    /**
     * Removes a device connection
     */
    fun removeConnection(device: UsbDevice) {
        deviceConnections[device.deviceName]?.let { connection ->
            try {
                connection.close()
            } catch (e: Exception) {
                // Log but don't crash on close errors
                println("Error closing connection: ${e.message}")
            }
        }
        deviceConnections.remove(device.deviceName)
        eventListener?.onDeviceDisconnected(device)
    }
    
    /**
     * Gets device connection if available
     */
    fun getDeviceConnection(device: UsbDevice): UsbDeviceConnection? {
        return deviceConnections[device.deviceName]
    }
    
    /**
     * Gets detailed information about a device
     */
    fun getDeviceInfo(device: UsbDevice): String {
        val isConnected = deviceConnections.containsKey(device.deviceName)
        return deviceDetector.getDeviceInfo(device, isConnected)
    }
    
    /**
     * Gets port analysis for a device
     */
    fun getPortInfo(device: UsbDevice): String {
        return portAnalyzer.getPortInfoString(device)
    }
    
    /**
     * Gets port analysis for all connected devices
     */
    fun getAllPortsInfo(): String {
        return portAnalyzer.getAllPortsInfoString(getConnectedDevices().values)
    }
    
    /**
     * Sends a command to a device
     */
    fun sendCommand(device: UsbDevice, command: String): UsbCommunicator.CommunicationResult {
        val connection = getDeviceConnection(device)
        return communicator.sendCommand(connection ?: return UsbCommunicator.CommunicationResult(
            success = false,
            message = "No connection available for ${device.deviceName}"
        ), device, command)
    }
    
    /**
     * Validates if a device is ready for communication
     */
    fun validateDeviceCommunication(device: UsbDevice): UsbCommunicator.CommunicationResult {
        val connection = getDeviceConnection(device)
        return communicator.validateConnection(connection, device)
    }
    
    /**
     * Gets communication capabilities for a device
     */
    fun getCommunicationCapabilities(device: UsbDevice): String {
        return communicator.getCommunicationCapabilities(device)
    }
    
    /**
     * Handles permission result from broadcast receiver
     */
    fun handlePermissionResult(device: UsbDevice, granted: Boolean) {
        if (granted) {
            eventListener?.onPermissionGranted(device)
            establishConnection(device)
        } else {
            eventListener?.onPermissionDenied(device)
        }
    }
    
    /**
     * Processes device attachment
     */
    fun handleDeviceAttached(device: UsbDevice) {
        requestPermission(device)
    }
    
    /**
     * Processes device detachment
     */
    fun handleDeviceDetached(device: UsbDevice) {
        removeConnection(device)
    }
    
    /**
     * Cleanup all resources
     */
    fun cleanup() {
        deviceConnections.values.forEach { connection ->
            try {
                connection.close()
            } catch (e: Exception) {
                // Log but don't crash on cleanup
                println("Error during cleanup: ${e.message}")
            }
        }
        deviceConnections.clear()
    }
    
    /**
     * Gets summary of current state
     */
    fun getStatusSummary(): String {
        val devices = getConnectedDevices()
        val connectedCount = deviceConnections.size
        
        return buildString {
            appendLine("USB Device Manager Status")
            appendLine("Connected Devices: ${devices.size}")
            appendLine("Active Connections: $connectedCount")
            
            if (devices.isNotEmpty()) {
                appendLine("\\nDevices:")
                devices.values.forEach { device ->
                    val isConnected = deviceConnections.containsKey(device.deviceName)
                    val status = if (isConnected) "Connected" else "Disconnected"
                    val displayName = deviceDetector.getDeviceDisplayName(device)
                    appendLine("• $displayName - $status")
                }
            }
        }
    }
}