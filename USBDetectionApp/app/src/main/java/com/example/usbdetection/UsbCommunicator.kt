package com.example.usbdetection

import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbEndpoint

/**
 * Handles USB device communication
 * Manages connections and data transfer with USB devices
 */
class UsbCommunicator {
    
    /**
     * Result of a communication attempt
     */
    data class CommunicationResult(
        val success: Boolean,
        val message: String,
        val bytesTransferred: Int = -1,
        val endpointAddress: String? = null
    )
    
    private val portAnalyzer = UsbPortAnalyzer()
    
    /**
     * Sends a text command to a USB device
     * Uses bulk transfer for reliable data transmission
     */
    fun sendCommand(
        connection: UsbDeviceConnection,
        device: UsbDevice,
        command: String
    ): CommunicationResult {
        return try {
            // Find the best endpoint for sending data
            val outEndpoint = portAnalyzer.findBulkOutEndpoint(device)
            
            if (outEndpoint == null) {
                return CommunicationResult(
                    success = false,
                    message = "No bulk output endpoint available for communication"
                )
            }
            
            // Convert command to bytes using UTF-8 encoding
            val commandBytes = command.toByteArray(Charsets.UTF_8)
            
            // Send the command with timeout
            val result = connection.bulkTransfer(
                outEndpoint, 
                commandBytes, 
                commandBytes.size, 
                UsbConstants.COMMAND_TIMEOUT_MS
            )
            
            if (result >= 0) {
                CommunicationResult(
                    success = true,
                    message = buildString {
                        appendLine("Command sent successfully!")
                        appendLine("Device: ${device.deviceName}")
                        appendLine("Port Address: 0x${outEndpoint.address.toString(16).uppercase()}")
                        appendLine("Command: \"$command\"")
                        append("Bytes Transferred: $result")
                    },
                    bytesTransferred = result,
                    endpointAddress = "0x${outEndpoint.address.toString(16).uppercase()}"
                )
            } else {
                CommunicationResult(
                    success = false,
                    message = "Failed to send command. Error code: $result\\nThis might indicate a device communication issue or timeout."
                )
            }
        } catch (e: SecurityException) {
            CommunicationResult(
                success = false,
                message = "Permission error: ${e.message}\\nUSB permission may be required."
            )
        } catch (e: Exception) {
            CommunicationResult(
                success = false,
                message = "Communication error: ${e.message}"
            )
        }
    }
    
    /**
     * Reads data from a USB device
     * Uses bulk transfer to receive data
     */
    fun readData(
        connection: UsbDeviceConnection,
        device: UsbDevice,
        bufferSize: Int = 1024
    ): CommunicationResult {
        return try {
            val inEndpoint = portAnalyzer.findBulkInEndpoint(device)
            
            if (inEndpoint == null) {
                return CommunicationResult(
                    success = false,
                    message = "No bulk input endpoint available for reading data"
                )
            }
            
            val buffer = ByteArray(bufferSize)
            val result = connection.bulkTransfer(
                inEndpoint, 
                buffer, 
                buffer.size, 
                UsbConstants.COMMAND_TIMEOUT_MS
            )
            
            if (result >= 0) {
                val receivedData = String(buffer, 0, result, Charsets.UTF_8)
                CommunicationResult(
                    success = true,
                    message = buildString {
                        appendLine("Data received successfully!")
                        appendLine("Device: ${device.deviceName}")
                        appendLine("Port Address: 0x${inEndpoint.address.toString(16).uppercase()}")
                        appendLine("Bytes Received: $result")
                        append("Data: \"$receivedData\"")
                    },
                    bytesTransferred = result,
                    endpointAddress = "0x${inEndpoint.address.toString(16).uppercase()}"
                )
            } else {
                CommunicationResult(
                    success = false,
                    message = "Failed to read data. Error code: $result"
                )
            }
        } catch (e: SecurityException) {
            CommunicationResult(
                success = false,
                message = "Permission error: ${e.message}"
            )
        } catch (e: Exception) {
            CommunicationResult(
                success = false,
                message = "Read error: ${e.message}"
            )
        }
    }
    
    /**
     * Sends a test command to verify device communication
     */
    fun sendTestCommand(
        connection: UsbDeviceConnection,
        device: UsbDevice
    ): CommunicationResult {
        val testCommand = "Hello Device!"
        return sendCommand(connection, device, testCommand)
    }
    
    /**
     * Validates if a device connection is ready for communication
     */
    fun validateConnection(
        connection: UsbDeviceConnection?,
        device: UsbDevice
    ): CommunicationResult {
        if (connection == null) {
            return CommunicationResult(
                success = false,
                message = "No active connection to device. Please grant USB permission first."
            )
        }
        
        // Check if device has communication endpoints
        val analysis = portAnalyzer.analyzeDevicePorts(device)
        
        if (!analysis.hasBulkOut && !analysis.hasBulkIn) {
            return CommunicationResult(
                success = false,
                message = "Device does not support bulk data transfer.\\nRequired endpoints not found."
            )
        }
        
        return CommunicationResult(
            success = true,
            message = buildString {
                appendLine("Device ready for communication")
                appendLine("Available endpoints:")
                if (analysis.hasBulkOut) appendLine("• Bulk OUT: ✓")
                if (analysis.hasBulkIn) appendLine("• Bulk IN: ✓")
                if (analysis.hasInterrupt) appendLine("• Interrupt: ✓")
                if (analysis.hasControl) append("• Control: ✓")
            }
        )
    }
    
    /**
     * Gets communication capabilities summary for a device
     */
    fun getCommunicationCapabilities(device: UsbDevice): String {
        val analysis = portAnalyzer.analyzeDevicePorts(device)
        
        return buildString {
            appendLine("Communication Capabilities for ${device.deviceName}:")
            appendLine("• Can Send Commands: ${if (analysis.hasBulkOut) "Yes" else "No"}")
            appendLine("• Can Receive Data: ${if (analysis.hasBulkIn) "Yes" else "No"}")
            appendLine("• Supports Interrupts: ${if (analysis.hasInterrupt) "Yes" else "No"}")
            append("• Total Endpoints: ${analysis.totalPorts}")
        }
    }
}