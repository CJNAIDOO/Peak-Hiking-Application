//Unit tests for the push notification helpers. Run with: npm test
const test = require('node:test');
const assert = require('node:assert/strict');
const { PUSH_TYPES, isValidFcmToken, buildHikeSavedMessage, findDeadTokens } = require('../utils/pushMessages');

const TOKEN = 'dQw4w9WgXcQ:APA91bH-example_token.value-1234567890';

test('accepts a realistic FCM token', () => {
    assert.equal(isValidFcmToken(TOKEN), true);
});

test('rejects missing, short, non-string and unsafe tokens', () => {
    assert.equal(isValidFcmToken(undefined), false);
    assert.equal(isValidFcmToken(''), false);
    assert.equal(isValidFcmToken('short'), false);
    assert.equal(isValidFcmToken(12345678901234567890), false);
    assert.equal(isValidFcmToken('a'.repeat(30) + ' <script>'), false);
});

test('hike saved message is a high-priority data message with string values', () => {
    const msg = buildHikeSavedMessage([TOKEN], { hikeId: 'u1_abc', distanceMeters: 2412.7 });
    assert.deepEqual(msg.tokens, [TOKEN]);
    assert.equal(msg.data.type, PUSH_TYPES.HIKE_SAVED);
    assert.equal(msg.data.hikeId, 'u1_abc');
    assert.equal(msg.data.distanceMeters, '2413');
    assert.equal(msg.android.priority, 'high');
    assert.equal(msg.notification, undefined);
    Object.values(msg.data).forEach((v) => assert.equal(typeof v, 'string'));
});

test('bad distance never produces NaN or a negative value', () => {
    assert.equal(buildHikeSavedMessage([TOKEN], { hikeId: 'x', distanceMeters: 'abc' }).data.distanceMeters, '0');
    assert.equal(buildHikeSavedMessage([TOKEN], { hikeId: 'x', distanceMeters: -50 }).data.distanceMeters, '0');
});

test('only permanently invalid tokens are marked for removal', () => {
    const tokens = ['ok', 'gone', 'temporary', 'bad'];
    const responses = [
        { success: true },
        { success: false, error: { code: 'messaging/registration-token-not-registered' } },
        { success: false, error: { code: 'messaging/internal-error' } },
        { success: false, error: { code: 'messaging/invalid-registration-token' } }
    ];
    assert.deepEqual(findDeadTokens(tokens, responses), ['gone', 'bad']);
});
