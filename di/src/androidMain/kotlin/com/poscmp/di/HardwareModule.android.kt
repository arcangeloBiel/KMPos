package com.poscmp.di

import com.poscmp.domain.gateway.PosTerminalGateway
import com.poscmp.hardware.acquirer.AcquirerPosTerminalGateway

actual fun acquirerTerminalGateway(): PosTerminalGateway? = AcquirerPosTerminalGateway()
