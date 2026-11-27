// Code Attribution
// Sending messages with the Firebase Admin SDK was adapted from the official Firebase documentation
// Link: https://firebase.google.com/docs/cloud-messaging/send/admin-sdk
// Link: https://firebase.google.com/docs/cloud-messaging/manage-tokens
// Google / Firebase
const { messaging } = require('../config/firebase');
const User = require('../models/User');
const { buildHikeSavedMessage, findDeadTokens } = require('../utils/pushMessages');

/*
    Part 3 real-time notifications: pushes "hike saved to the cloud" to every phone the user
    has signed in on. Tokens FCM reports as dead are removed so they aren't retried forever.
*/
const notifyHikeSaved = async (user, hike) => {
    const tokens = Array.isArray(user.fcmTokens) ? user.fcmTokens : [];
    if (tokens.length === 0) {
        console.log(`[push] user ${user.userId} has no registered phones, skipping`);
        return;
    }

    const result = await messaging.sendEachForMulticast(buildHikeSavedMessage(tokens, hike));
    console.log(`[push] hike_saved for ${hike.hikeId}: ${result.successCount} sent, ${result.failureCount} failed`);

    const dead = findDeadTokens(tokens, result.responses);
    if (dead.length) {
        await User.removeFcmTokens(user.userId, dead);
        console.log(`[push] removed ${dead.length} expired token(s) for user ${user.userId}`);
    }
};

module.exports = { notifyHikeSaved };
