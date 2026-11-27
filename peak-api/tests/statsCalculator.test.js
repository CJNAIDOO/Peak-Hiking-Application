//Unit tests for the profile stats maths. Run with: npm test
const test = require('node:test');
const assert = require('node:assert/strict');
const { calculateStats } = require('../utils/statsCalculator');

const hike = (distanceMeters, movingTimeMs, extra = {}) => ({
    distanceMeters, movingTimeMs, elevationGainMeters: 0, endTime: 1000, ...extra
});

test('no hikes gives zeros and no pace', () => {
    const s = calculateStats([]);
    assert.equal(s.totalHikes, 0);
    assert.equal(s.totalDistanceMeters, 0);
    assert.equal(s.averageDistanceMeters, 0);
    assert.equal(s.averagePaceSecondsPerKm, null);
    assert.equal(s.lastHikeAt, null);
});

test('one hike: 1 km in 10 minutes is 600 s/km', () => {
    const s = calculateStats([hike(1000, 600000)]);
    assert.equal(s.totalHikes, 1);
    assert.equal(s.averagePaceSecondsPerKm, 600);
    assert.equal(s.longestHikeMeters, 1000);
});

test('pace is weighted by distance, not averaged per hike', () => {
    //1 km in 10 min + 3 km in 18 min = 4 km in 28 min = 420 s/km (mean of paces would be 480)
    const s = calculateStats([hike(1000, 600000), hike(3000, 1080000)]);
    assert.equal(s.averagePaceSecondsPerKm, 420);
    assert.equal(s.averageDistanceMeters, 2000);
});

test('hikes under 10 m are ignored for pace but still counted', () => {
    const s = calculateStats([hike(1000, 600000), hike(0, 300000)]);
    assert.equal(s.totalHikes, 2);
    assert.equal(s.averagePaceSecondsPerKm, 600);
    assert.equal(s.totalMovingTimeMs, 900000);
});

test('totals, longest and latest hike', () => {
    const s = calculateStats([
        hike(500, 300000, { elevationGainMeters: 20, endTime: 2000 }),
        hike(2500, 900000, { elevationGainMeters: 80, endTime: 5000 })
    ]);
    assert.equal(s.totalDistanceMeters, 3000);
    assert.equal(s.totalElevationGainMeters, 100);
    assert.equal(s.longestHikeMeters, 2500);
    assert.equal(s.lastHikeAt, 5000);
});