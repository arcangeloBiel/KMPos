package com.jakatech.evopos.di

import com.jakatech.evopos.domain.gateway.PosTerminalGateway
import com.jakatech.evopos.hardware.acquirer.AcquirerPosTerminalGateway

actual fun acquirerTerminalGateway(): PosTerminalGateway? = AcquirerPosTerminalGateway()
