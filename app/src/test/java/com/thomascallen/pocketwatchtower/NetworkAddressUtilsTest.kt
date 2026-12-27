package com.thomascallen.pocketwatchtower

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkAddressUtilsTest {
    @Test fun recognizesPrivateAndLinkLocalIpv4() {
        listOf("10.0.0.1", "172.16.0.1", "172.31.255.254", "192.168.1.1", "169.254.1.1")
            .forEach { assertTrue("$it should be local", isLocalGateway(it)) }
    }

    @Test fun rejectsPublicAndNonLocalIpv4() {
        listOf("8.8.8.8", "172.15.0.1", "172.32.0.1", "192.167.1.1", "127.0.0.1")
            .forEach { assertFalse("$it should not be a router gateway", isLocalGateway(it)) }
    }

    @Test fun recognizesIpv6UniqueLocalAndLinkLocal() {
        assertTrue(isLocalGateway("fd12:3456:789a::1"))
        assertTrue(isLocalGateway("fe80::1"))
    }

    @Test fun rejectsPublicAndLoopbackIpv6() {
        assertFalse(isLocalGateway("2001:4860:4860::8888"))
        assertFalse(isLocalGateway("::1"))
    }

    @Test fun formatsIpv6AuthorityForUrl() {
        assertEquals("[fd12:3456:789a:0:0:0:0:1]", gatewayUrlHost("fd12:3456:789a::1"))
    }

    @Test fun validatesHostnames() {
        assertTrue(isValidLookupName("example.org"))
        assertTrue(isValidLookupName("sub-domain.example.org"))
        assertFalse(isValidLookupName(""))
        assertFalse(isValidLookupName("-bad.example"))
        assertFalse(isValidLookupName("bad..example"))
        assertFalse(isValidLookupName("https://example.org"))
        assertFalse(isValidLookupName("example.org/path"))
    }
}
