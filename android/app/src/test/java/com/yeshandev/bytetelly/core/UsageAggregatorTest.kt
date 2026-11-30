package com.yeshandev.bytetelly.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class UsageAggregatorTest {
    @Test fun classifiesUids() {
        assertEquals(Owner.RemovedApps, UsageAggregator.ownerOf(-4))
        assertEquals(Owner.Tethering, UsageAggregator.ownerOf(-5))
        assertEquals(Owner.System, UsageAggregator.ownerOf(0))
        assertEquals(Owner.System, UsageAggregator.ownerOf(1000))
        assertEquals(Owner.System, UsageAggregator.ownerOf(1_001_013)) // media in user 10
        assertEquals(Owner.App(10_123), UsageAggregator.ownerOf(10_123))
        assertEquals(Owner.App(1_010_123), UsageAggregator.ownerOf(1_010_123)) // app in user 10
    }

    @Test fun mergesBucketsPerOwnerAndComputesShares() {
        val result = UsageAggregator.aggregate(
            listOf(
                UidTraffic(10_100, Traffic(600, 0)), // foreground bucket
                UidTraffic(10_100, Traffic(200, 0)), // background bucket, same app
                UidTraffic(1000, Traffic(100, 0)),
                UidTraffic(1013, Traffic(50, 50)), // both system UIDs group together
                UidTraffic(10_200, Traffic(0, 0)), // no traffic: dropped
            ),
        )
        assertEquals(listOf(Owner.App(10_100), Owner.System), result.map { it.owner })
        assertEquals(800L, result[0].traffic.totalBytes)
        assertEquals(0.8f, result[0].share, 0.0001f)
        assertEquals(0.2f, result[1].share, 0.0001f)
    }

    @Test fun tiesAreOrderedDeterministically() {
        val a = UsageAggregator.aggregate(listOf(UidTraffic(10_300, Traffic(5, 0)), UidTraffic(10_200, Traffic(5, 0))))
        val b = UsageAggregator.aggregate(listOf(UidTraffic(10_200, Traffic(5, 0)), UidTraffic(10_300, Traffic(5, 0))))
        assertEquals(a.map { it.owner }, b.map { it.owner })
    }

    @Test fun emptyInputGivesEmptyResult() {
        assertTrue(UsageAggregator.aggregate(emptyList()).isEmpty())
    }

    @Test fun dailyTotalsAssignBucketsByStart() {
        val zone = TimeZone.getTimeZone("UTC")
        val now = 3 * 86_400_000L + 3_600_000L // day 3, 01:00
        val days = TimeRanges.dailyRanges(3, now, zone)
        val buckets = listOf(
            86_400_000L + 1_000 to Traffic(10, 1), // day 1
            2 * 86_400_000L - 1 to Traffic(5, 0), // last ms of day 1
            3 * 86_400_000L to Traffic(7, 7), // today
            0L to Traffic(100, 100), // before the window: ignored
        )
        val totals = UsageAggregator.dailyTotals(days, buckets).map { it.traffic }
        assertEquals(listOf(Traffic(15, 1), Traffic.ZERO, Traffic(7, 7)), totals)
    }
}
