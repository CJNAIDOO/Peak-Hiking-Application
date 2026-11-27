const express = require('express');
const router = express.Router();

const { registerWithEmail, authenticateWithGoogle, loginWithEmail } = require('../controllers/authController');
const { validateEmailRegisterInput, validateGoogleAuthInput, validateEmailLoginInput } = require('../middleware/validateAuthInput');
const { authLimiter } = require('../middleware/rateLimiter');
const { validatePassword } = require('../middleware/validatePassword');
const { protect } = require('../middleware/authMiddleware');


router.get('/me', protect, (req, res) => {
    res.json({ message: 'Token verified', user: req.user });
});

//NB: ORDER MATTERS - rate limiting first, then input validation, then the handler.
router.post('/register', authLimiter, validateEmailRegisterInput, validatePassword, registerWithEmail);
router.post('/google', authLimiter, validateGoogleAuthInput, authenticateWithGoogle);
router.post('/login', authLimiter, validateEmailLoginInput, loginWithEmail);

module.exports = router;