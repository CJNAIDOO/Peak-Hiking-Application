/*
    Part 3: pure helpers for push notifications (no Firebase imports, so they are unit tested in CI).

    PEAK sends DATA messages rather than notification messages: the phone builds the text itself,
    so it appears in the user's chosen language (English, isiZulu or isiXhosa) and respects the
    notification switches in the app's Settings.
*/

const PUSH_TYPES = Object.freeze({ HIKE_SAVED: 'hike_saved' });

//FCM tokens are long opaque strings; this only rejects obviously wrong input
const FCM_TOKEN_PATTERN = /^[A-Za-z0-9_:\-.]{20,4096}$/;

const isValidFcmToken = (token) => typeof token === 'string' && FCM_TOKEN_PATTERN.test(token);

//Builds the multicast message for "this hike is now saved in the cloud". FCM data values must be strings.
const buildHikeSavedMessage = (tokens, hike) => ({
    tokens,
    data: {
        type: PUSH_TYPES.HIKE_SAVED,
        hikeId: String(hike.hikeId ?? ''),
        distanceMeters: String(Math.max(0, Math.round(Number(hike.distanceMeters) || 0)))
    },
    //High priority so it is delivered straight away, even while the phone is idle
    android: { priority: 'high' }
});

//Error codes meaning the token will never work again and should be removed from the user
const DEAD_TOKEN_CODES = new Set([
    'messaging/registration-token-not-registered',
    'messaging/invalid-registration-token',
    'messaging/invalid-argument'
]);

//Given the tokens sent to and FCM's per-token responses, returns the tokens to delete
const findDeadTokens = (tokens, responses) =>
    tokens.filter((_, i) => {
        const r = responses[i];
        return r && !r.success && r.error && DEAD_TOKEN_CODES.has(r.error.code);
    });

module.exports = { PUSH_TYPES, isValidFcmToken, buildHikeSavedMessage, findDeadTokens };
