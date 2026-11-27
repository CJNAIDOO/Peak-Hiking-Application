const bcrypt = require('bcrypt');
const crypto = require('crypto');
const jwt = require('jsonwebtoken');
const { auth } = require('../config/firebase');
const User = require('../models/User');

// Reusable function for issuing JWTs
const createToken = (user) => {
    //code attribution
    //this method was taken from
    //INSY7314 MODULE MANUAL
    return jwt.sign(
        { userId: user.userId, email: user.email },
        process.env.JWT_SECRET,
        { expiresIn: process.env.JWT_EXPIRES_IN || '1h' }
    );
};


//Code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const registerWithEmail = async (req, res, next) => {
    /*
        POST /api/auth/register - EMAIL/PASSWORD path.
        The user supplies a real password, which we bcrypt-hash and store as passwordHash
    */
    try {
        const { email, password, displayName } = req.body;

        // if user with that unique email already exists return appropriate status
        const existingUser = await User.findByEmail(email);
        if (existingUser) {
            return res.status(409).json({ error: 'User already exists', code: 'USER_EXISTS' });
        }

        //hash password provided
        const passwordHash = await bcrypt.hash(password, 12);

        //create user - store password hash not password
        const user = await User.create({ email, passwordHash, displayName });
        //create jwt for user
        const token = createToken(user);

        //return appropriate status if registration was successful
        res.status(201).json({
            message: 'User registered',
            token,
            user: {
                userId: user.userId,
                email: user.email,
                displayName: user.displayName
            }
        });
    } catch (error) {
        next(error);
    }
};

//code attribution
//this method was taken from:
//Firebase Admin SDK Verification Docs
//https://firebase.google.com/docs/auth/admin/verify-id-tokens
const authenticateWithGoogle = async (req, res, next) => {
    /*
        POST /api/auth/google - GOOGLE SSO path (handles BOTH first-time signup
        and returning login in one call, exactly like Firebase's signInWithCredential does on the client
    */
    try {
        const { idToken, displayName } = req.body;

        if (!idToken) {
            return res.status(400).json({ error: 'ID token is required', code: 'MISSING_FIELDS' });
        }

        const decoded = await auth.verifyIdToken(idToken);
        const { email, name } = decoded;

        if (!email) {
            return res.status(400).json({ error: 'Google account has no email address', code: 'GOOGLE_NO_EMAIL' });
        }

        let user = await User.findByEmail(email);

        if (!user) {
            // Uses a random secret since the Firebase UID is not actually secret
            // (it appears in the decoded token itself) and this field is never
            // used to authenticate on the Google path regardless.
            const randomSecret = crypto.randomBytes(32).toString('hex');
            const passwordHash = await bcrypt.hash(randomSecret, 12);

            const fallbackName = displayName || name || email.split('@')[0];

            user = await User.create({
                email,
                passwordHash,
                displayName: fallbackName
            });
        }

        const token = createToken(user);

        res.status(200).json({
            message: 'Authenticated with Google',
            token,
            user: {
                userId: user.userId,
                email: user.email,
                displayName: user.displayName
            }
        });
    } catch (error) {
        console.log('GOOGLE AUTH ERROR:', error.code, error.message);
        if (error.code && error.code.startsWith('auth/')) {
            return res.status(401).json({ error: 'Invalid or expired Google token', code: 'GOOGLE_TOKEN_INVALID' });
        }
        next(error);
    }
};

const loginWithEmail = async (req, res, next) => {
    try {
        const { email, password } = req.body;

        const user = await User.findByEmail(email);
        if (!user) {
            // Deliberately vague — "User not found" vs "wrong password" being different messages lets an attacker enumerate valid emails.
            return res.status(401).json({ error: 'Invalid email or password', code: 'INVALID_CREDENTIALS' });
        }

        const passwordMatches = await bcrypt.compare(password, user.passwordHash);
        if (!passwordMatches) {
            return res.status(401).json({ error: 'Invalid email or password', code: 'INVALID_CREDENTIALS' });
        }

        const token = createToken(user);

        res.status(200).json({
            message: 'Login successful',
            token,
            user: {
                userId: user.userId,
                email: user.email,
                displayName: user.displayName
            }
        });
    } catch (error) {
        next(error);
    }
};

module.exports = { registerWithEmail, authenticateWithGoogle, loginWithEmail };