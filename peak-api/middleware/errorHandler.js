//code attribution
//this method was taken from
//INSY7314 MODULE MANUAL
const errorHandler = (err, req, res, next) => {
    console.error(err.message);
    res.status(500).json({
        error: 'Something went wrong', code: 'SERVER_ERROR'
    });
};

module.exports = errorHandler;