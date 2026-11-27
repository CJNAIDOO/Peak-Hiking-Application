const jwt = require('jsonwebtoken');
const User = require('../models/User');

//code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const protect = async (req, res, next) => {
    const authHeader = req.headers.authorization;

    if (!authHeader || !authHeader.startsWith('Bearer ')) {
        return res.status(401).json({ error: 'No token provided', code: 'NO_TOKEN' });
    }

    const token = authHeader.split(' ')[1];

    try {
        const decoded = jwt.verify(token, process.env.JWT_SECRET);
        const user = await User.findById(decoded.userId);

        if (!user) {
            return res.status(401).json({ error: 'User no longer exists', code: 'USER_NOT_FOUND' });
        }

        //Attaches the current user doc so controllers can read req.user.userId, etc.
        req.user = user;
        next();
    } catch (error) {
        return res.status(401).json({ error: 'Invalid or expired token', code: 'TOKEN_INVALID' });
    }
};

module.exports = { protect };