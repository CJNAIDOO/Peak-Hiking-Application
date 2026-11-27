

//code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const validateEmailRegisterInput = (req, res, next) => {
    /*  
        Validates the EMAIL/PASSWORD registration path.
        email, password, and displayName are required; no 'role' field exists
        in Peak's schema (unlike the reference project's freelancer/client split).
    */
    const { email, password, displayName } = req.body;

    if (!email || !password || !displayName) {
        return res.status(400).json({ error: 'Email, password, and displayName are required', code: 'MISSING_FIELDS' });
    }

    if (typeof email !== 'string' || typeof password !== 'string' || typeof displayName !== 'string') {
        return res.status(400).json({ error: 'Email, password, and displayName must be text values', code: 'INVALID_FIELD_TYPE' });
    }

    if (!/^\S+@\S+\.\S+$/.test(email)) {
        return res.status(400).json({ error: 'Please provide a valid email address', code: 'INVALID_EMAIL' });
    }

    req.body = {
        email: email.toLowerCase().trim(),
        password,
        displayName: displayName.trim()
    };

    next();
};

//code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const validateGoogleAuthInput = (req, res, next) => {
    /* 
        Validates the GOOGLE SSO registration/login path.
        Only an idToken is required here - no password field exists on this path at all, 
        since Firebase already verified the user's identity.
    */
    const { idToken, displayName } = req.body;

    if (!idToken) {
        return res.status(400).json({ error: 'idToken is required', code: 'MISSING_FIELDS' });
    }

    if (typeof idToken !== 'string') {
        return res.status(400).json({ error: 'idToken must be a text value', code: 'INVALID_FIELD_TYPE' });
    }

    next();
};


const validateEmailLoginInput = (req, res, next) => {
    /* 
        Validates the EMAIL/PASSWORD LOGIN path. Unlike registration, no displayName
        or password-strength check needed here — we're just checking these fields
        exist before attempting to verify them against Firestore.
    */
    const { email, password } = req.body;

    if (!email || !password) {
        return res.status(400).json({ error: 'Email and password are required', code: 'MISSING_FIELDS' });
    }

    if (typeof email !== 'string' || typeof password !== 'string') {
        return res.status(400).json({ error: 'Email and password must be text values', code: 'INVALID_FIELD_TYPE' });
    }

    req.body.email = email.toLowerCase().trim();
    next();
};

module.exports = {
    validateEmailRegisterInput,
    validateGoogleAuthInput,
    validateEmailLoginInput
};