package com.example.usbdetection

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbEndpoint

/**
 * Analyzes USB device ports and endpoints
 * Provides detailed information about device communication capabilities
 */
class UsbPortAnalyzer {
    
    /**
     * Data class to hold endpoint information in a structured way
     */
    data class EndpointInfo(
        val endpoint: UsbEndpoint,
        val index: Int,
        val type: String,
        val direction: String,
        val address: String
    )
    
    /**
     * Data class to hold port analysis results for a device
     */
    data class PortAnalysis(
        val deviceName: String,
        val totalPorts: Int,
        val endpoints: List<EndpointInfo>,
        val hasBulkIn: Boolean,
        val hasBulkOut: Boolean,
        val hasInterrupt: Boolean,
        val hasControl: Boolean
    )
    
    /**
     * Scans all endpoints for a USB device
     * Returns a list of all available endpoints
     */
    fun scanDevicePorts(device: UsbDevice): List<UsbEndpoint> {
        val endpoints = mutableListOf<UsbEndpoint>()
        
        try {
            for (i in 0 until device.interfaceCount) {
                val usbInterface = device.getInterface(i)
                for (j in 0 until usbInterface.endpointCount) {
                    val endpoint = usbInterface.getEndpoint(j)
                    endpoints.add(endpoint)
                }
            }
        } catch (e: SecurityException) {
            // Handle case where we don't have permission
            println("Permission denied accessing device interfaces: ${e.message}")
        } catch (e: Exception) {
            println("Error scanning device ports: ${e.message}")
        }
        
        return endpoints
    }
    
    /**
     * Analyzes all ports and provides detailed information
     */
    fun analyzeDevicePorts(device: UsbDevice): PortAnalysis {
        val endpoints = scanDevicePorts(device)
        val endpointInfoList = mutableListOf<EndpointInfo>()
        
        var hasBulkIn = false
        var hasBulkOut = false
        var hasInterrupt = false
        var hasControl = false
        
        endpoints.forEachIndexed { index, endpoint ->
            val type = UsbConstants.getEndpointTypeName(endpoint.type)
            val direction = UsbConstants.getEndpointDirectionName(endpoint.direction)
            val address = "0x${endpoint.address.toString(16).uppercase()}"
            
            endpointInfoList.add(
                EndpointInfo(endpoint, index, type, direction, address)
            )
            
            // Check endpoint capabilities
            when (endpoint.type) {
                UsbConstants.USB_ENDPOINT_XFER_BULK -> {
                    if (endpoint.direction == UsbConstants.USB_DIR_IN) hasBulkIn = true
                    if (endpoint.direction == UsbConstants.USB_DIR_OUT) hasBulkOut = true
                }
                UsbConstants.USB_ENDPOINT_XFER_INT -> hasInterrupt = true
                UsbConstants.USB_ENDPOINT_XFER_CONTROL -> hasControl = true
            }
        }
        
        return PortAnalysis(
            deviceName = device.deviceName ?: "Unknown Device",
            totalPorts = endpoints.size,
            endpoints = endpointInfoList,
            hasBulkIn = hasBulkIn,
            hasBulkOut = hasBulkOut,
            hasInterrupt = hasInterrupt,
            hasControl = hasControl
        )
    }
    
    /**
     * Creates a formatted string with port information for a single device
     */
    fun getPortInfoString(device: UsbDevice): String {
        val analysis = analyzeDevicePorts(device)
        
        return buildString {
            appendLine("Device: ${analysis.deviceName}")
            appendLine("Available Ports: ${analysis.totalPorts}")
            
            if (analysis.endpoints.isNotEmpty()) {
                analysis.endpoints.forEach { endpoint ->
                    appendLine("Port ${endpoint.index}: ${endpoint.type} - ${endpoint.direction} (${endpoint.address})")
                }
                
                appendLine()
                appendLine("Capabilities:")
                appendLine("• Bulk IN: ${if (analysis.hasBulkIn) "✓" else "✗"}")
                appendLine("• Bulk OUT: ${if (analysis.hasBulkOut) "✓" else "✗"}")
                appendLine("• Interrupt: ${if (analysis.hasInterrupt) "✓" else "✗"}")
                append("• Control: ${if (analysis.hasControl) "✓" else "✗"}")
            } else {
                append("No endpoints accessible (permission required)")
            }
        }
    }
    
    /**
     * Creates a formatted string with port information for multiple devices
     */
    fun getAllPortsInfoString(devices: Collection<UsbDevice>): String {
        if (devices.isEmpty()) {
            return "No USB devices connected"
        }
        
        return buildString {
            devices.forEachIndexed { index, device ->
                if (index > 0) appendLine()
                append("=== ${device.deviceName} ===")
                appendLine()
                append(getPortInfoString(device))
                if (index < devices.size - 1) appendLine()
            }
        }
    }
    
    /**
     * Finds the best endpoint for bulk data transfer
     * Prioritizes bulk OUT endpoints for sending commands
     */
    fun findBulkOutEndpoint(device: UsbDevice): UsbEndpoint? {
        val endpoints = scanDevicePorts(device)
        return endpoints.find { 
            it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && 
            it.direction == UsbConstants.USB_DIR_OUT 
        }
    }
    
    /**
     * Finds the best endpoint for receiving bulk data
     */
    fun findBulkInEndpoint(device: UsbDevice): UsbEndpoint? {
        val endpoints = scanDevicePorts(device)
        return endpoints.find { 
            it.type == UsbConstants.USB_ENDPOINT_XFER_BULK && 
            it.direction == UsbConstants.USB_DIR_IN 
        }
    }
}