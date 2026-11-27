const Hike = require('../models/Hike');
const { notifyHikeSaved } = require('../services/pushService');

//remoteId: UUID from the phone (36 chars with dashes) or 32-char hex for trips migrated from Part 2
const REMOTE_ID_PATTERN = /^[A-Za-z0-9-]{8,64}$/;

//Small tolerance (ms) for clock rounding between movingTime and the start/end timestamps
const MOVING_TIME_TOLERANCE_MS = 5000;

const isNonNegativeNumber = (value) => typeof value === 'number' && Number.isFinite(value) && value >= 0;

/*
    Validates a hike body. Returns null if valid, or { error, code } describing the first problem.
    Codes are stable identifiers the app can translate (see roadmap, Phase 5).
*/
const validateHike = (body) => {
    const { remoteId, startTime, endTime, movingTimeMs, distanceMeters, elevationGainMeters } = body || {};

    if (typeof remoteId !== 'string' || !REMOTE_ID_PATTERN.test(remoteId)) {
        return { error: 'remoteId must be a valid id string', code: 'INVALID_HIKE' };
    }
    for (const [name, value] of Object.entries({ startTime, endTime, movingTimeMs, distanceMeters, elevationGainMeters })) {
        if (!isNonNegativeNumber(value)) {
            return { error: `${name} must be a number of 0 or more`, code: 'INVALID_HIKE' };
        }
    }
    if (endTime <= startTime) {
        return { error: 'endTime must be after startTime', code: 'INVALID_HIKE' };
    }
    if (movingTimeMs > (endTime - startTime) + MOVING_TIME_TOLERANCE_MS) {
        return { error: 'movingTimeMs cannot be longer than the hike itself', code: 'INVALID_HIKE' };
    }
    return null;
};

// POST /api/hikes - save one finished hike for the logged-in user (called by the app's sync worker)
const createHike = async (req, res, next) => {
    try {
        const problem = validateHike(req.body);
        if (problem) {
            console.warn(`[hikes] rejected hike from user ${req.user.userId}: ${problem.error}`);
            return res.status(400).json(problem);
        }

        //The owner ALWAYS comes from the verified token (req.user), never from the request body,
        //so one user can't save hikes into another user's profile.
        const { hike, created } = await Hike.upsert(req.user.userId, req.body);

        console.log(`[hikes] ${created ? 'created' : 'updated'} ${hike.hikeId}`);

        //Part 3 real-time notification: push "hike saved" to the user's phones via FCM.
        //Only for new hikes (a retried upload doesn't notify twice). Not awaited, so a slow or
        //failed push never delays or breaks the upload itself.
        if (created) {
            notifyHikeSaved(req.user, hike).catch((err) =>
                console.error(`[push] hike-saved push failed for ${hike.hikeId}: ${err.message}`));
        }
        res.status(created ? 201 : 200).json({
            message: created ? 'Hike saved' : 'Hike updated',
            created,
            hike
        });
    } catch (error) {
        next(error);
    }
};

// GET /api/hikes - every hike belonging to the logged-in user, newest first
const getMyHikes = async (req, res, next) => {
    try {
        const hikes = await Hike.findByUser(req.user.userId);
        res.status(200).json({ hikes });
    } catch (error) {
        next(error);
    }
};

module.exports = { createHike, getMyHikes, validateHike };