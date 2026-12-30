package com.example

import com.example.data.ParcSpools
import com.example.data.ParcStatus
import com.example.data.WeldJoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ParcSpoolsTest {

    private fun joint(
        iso: String = "100200-P-000-539-03",
        spool: String = "SP07",
        number: String = "S01",
        rt: String = "ACCEPTED",
        status: String = "COMPLETED"
    ) = WeldJoint(isoNumber = iso, spoolNumber = spool, jointNumber = number, rt = rt, status = status)

    private fun statusOf(vararg joints: WeldJoint) = ParcSpools.fromWelds(joints.toList()).single().status

    @Test
    fun `groups joints by iso and spool ignoring case and spaces`() {
        val spools = ParcSpools.fromWelds(
            listOf(
                joint(number = "S02"),
                joint(iso = " 100200-p-000-539-03 ", spool = "sp07", number = "S01"),
                joint(spool = "SP08")
            )
        )
        assertEquals(listOf("SP07", "SP08"), spools.map { it.spoolNumber })
        assertEquals(listOf("S01", "S02"), spools[0].joints.map { it.jointNumber })
    }

    @Test
    fun `same spool number on two isos stays separate`() {
        val spools = ParcSpools.fromWelds(listOf(joint(iso = "ISO-1"), joint(iso = "ISO-2")))
        assertEquals(2, spools.size)
    }

    @Test
    fun `most serious joint decides the status`() {
        val ok = joint()
        val pending = joint(number = "S02", rt = "PENDING", status = "PENDING_NDT")
        val repair = joint(number = "S03", rt = "REJECTED", status = "REPAIR_REQUIRED")
        val inProgress = joint(number = "S04", status = "IN_PROGRESS")

        assertEquals(ParcStatus.NO_OPEN_POINT, statusOf(ok))
        assertEquals(ParcStatus.IN_PROGRESS, statusOf(ok, inProgress))
        assertEquals(ParcStatus.PENDING_NDT, statusOf(ok, inProgress, pending))
        assertEquals(ParcStatus.REPAIR, statusOf(ok, inProgress, pending, repair))
    }

    @Test
    fun `counts a rejected joint once`() {
        val spool = ParcSpools.fromWelds(
            listOf(joint(rt = "REJECTED", status = "PENDING_NDT"), joint(number = "S02", rt = "PENDING"))
        ).single()
        assertEquals(1, spool.repairCount)
        assertEquals(1, spool.pendingNdtCount)
    }

    @Test
    fun `short numeric query matches the end of the reference`() {
        val spool = ParcSpools.fromWelds(listOf(joint())).single()
        assertTrue(ParcSpools.matches(spool, "539 3 7"))
        assertTrue(ParcSpools.matches(spool, "3 07"))
        assertFalse(ParcSpools.matches(spool, "539 3 8"))
        assertFalse(ParcSpools.matches(spool, "539 7"))
    }

    @Test
    fun `text query needs every word`() {
        val spool = ParcSpools.fromWelds(listOf(joint())).single()
        assertTrue(ParcSpools.matches(spool, ""))
        assertTrue(ParcSpools.matches(spool, "539"))
        assertTrue(ParcSpools.matches(spool, "p-000 sp07"))
        assertFalse(ParcSpools.matches(spool, "p-000 sp08"))
    }

    @Test
    fun `no welds gives no spools`() {
        assertTrue(ParcSpools.fromWelds(emptyList()).isEmpty())
    }
}
