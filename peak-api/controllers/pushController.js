const User = require('../models/User');
const { isValidFcmToken } = require('../utils/pushMessages');

// POST /api/users/me/fcm-token - register this phone for push notifications (Part 3)
const registerPushToken = async (req, res, next) => {
    try {
        const { token } = req.body || {};
        if (!isValidFcmToken(token)) {
            console.warn(`[push] rejected token registration from user ${req.user.userId}`);
            return res.status(400).json({ error: 'token must be a valid FCM registration token', code: 'INVALID_PUSH_TOKEN' });
        }

        //The owner comes from the verified JWT, never from the body
        await User.addFcmToken(req.user.userId, token);
        console.log(`[push] phone registered for user ${req.user.userId}`);
        res.status(204).end();
    } catch (error) {
        next(error);
    }
};

module.exports = { registerPushToken };
