/*
    Profile stats maths (Part 3, Feature 4).
    Pure function with no database access, so it can be unit tested (tests/statsCalculator.test.js).
    The Android app has the same rules in StatsCalculator.kt, so stats shown offline
    (from the phone) and online (from this API) agree.
*/

//Hikes shorter than this are treated as GPS noise for pace (e.g. Start then Stop without moving)
const MIN_DISTANCE_FOR_PACE_METERS = 10;

const calculateStats = (hikes = []) => {
    const totalHikes = hikes.length;

    let totalDistanceMeters = 0;
    let totalElevationGainMeters = 0;
    let totalMovingTimeMs = 0;
    let longestHikeMeters = 0;
    let lastHikeAt = null;

    //Pace only uses hikes that actually covered ground, so standing still doesn't drag it down
    let paceDistanceMeters = 0;
    let paceTimeMs = 0;

    for (const hike of hikes) {
        const distance = Number(hike.distanceMeters) || 0;
        const movingTime = Number(hike.movingTimeMs) || 0;

        totalDistanceMeters += distance;
        totalElevationGainMeters += Number(hike.elevationGainMeters) || 0;
        totalMovingTimeMs += movingTime;
        longestHikeMeters = Math.max(longestHikeMeters, distance);

        if (hike.endTime && (lastHikeAt === null || hike.endTime > lastHikeAt)) {
            lastHikeAt = hike.endTime;
        }

        if (distance >= MIN_DISTANCE_FOR_PACE_METERS && movingTime > 0) {
            paceDistanceMeters += distance;
            paceTimeMs += movingTime;
        }
    }

    return {
        totalHikes,
        totalDistanceMeters,
        totalElevationGainMeters,
        totalMovingTimeMs,
        averageDistanceMeters: totalHikes > 0 ? totalDistanceMeters / totalHikes : 0,
        //Weighted average: total time / total distance (not the mean of each hike's pace)
        averagePaceSecondsPerKm: paceDistanceMeters > 0
            ? (paceTimeMs / 1000) / (paceDistanceMeters / 1000)
            : null,
        longestHikeMeters,
        lastHikeAt
    };
};

module.exports = { calculateStats, MIN_DISTANCE_FOR_PACE_METERS };