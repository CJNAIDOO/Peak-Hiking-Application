const { check, validationResult } = require('express-validator');

const passwordValidationRules = [
    //code attribution
    //this method was taken from stackoverflow
    //https://stackoverflow.com/a/71001047
    //Chris Payne
    //https://stackoverflow.com/users/18129352/chris-payne
    check('password', 'Password must be atleast 8 characters long, and must contain at least one number, capital letter and special character (@$!%*?&)')
        .isLength({ min: 8 })
        .matches(/[A-Z]/)
        .matches(/[0-9]/)
        .matches(/[@$!%*?&]/)
];

//code attribution
//this method was taken from stackoverflow
//https://stackoverflow.com/a/71406054
//Apoorva Chikara
//https://stackoverflow.com/users/7025699/apoorva-chikara
const validate = (req, res, next) => {
    const errors = validationResult(req);
    if (!errors.isEmpty()) {
        return res.status(400).json({ error: errors.array()[0].msg, code: 'PASSWORD_WEAK' });
    }
    next();
};

const validatePassword = [...passwordValidationRules, validate];

module.exports = { validatePassword };