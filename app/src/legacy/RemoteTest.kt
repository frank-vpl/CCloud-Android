package com.hosseinpira.ccloud

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [23, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33])
class RemoteTest : RemoteSuite()
