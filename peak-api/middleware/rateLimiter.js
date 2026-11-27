//code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const rateLimit = require('express-rate-limit');

const authLimiter = rateLimit({
    windowMs: 15 * 60 * 1000, // 15 minute window
    max: 5, // allows 20 attempts within the allocated time window
    standardHeaders: true,
    legacyHeaders: false,
    message: { error: 'Too many authentication attempts. Please try again later.', code: 'RATE_LIMITED' }
});

module.exports = { authLimiter };