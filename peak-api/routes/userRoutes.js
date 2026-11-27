const express = require('express');
const router = express.Router();

const { protect } = require('../middleware/authMiddleware');
const { getMyStats } = require('../controllers/statsController');
const { registerPushToken } = require('../controllers/pushController');

//"me" = the user in the JWT; there is deliberately no /:userId/stats route
router.get('/me/stats', protect, getMyStats);

//Part 3: the app registers this phone for push notifications (Firebase Cloud Messaging)
router.post('/me/fcm-token', protect, registerPushToken);

module.exports = router;