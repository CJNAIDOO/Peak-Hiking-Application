const express = require('express');
const router = express.Router();

const { protect } = require('../middleware/authMiddleware');
const { createHike, getMyHikes } = require('../controllers/hikesController');

//Both routes require a valid JWT; protect attaches the user to req.user
router.post('/', protect, createHike);
router.get('/', protect, getMyHikes);

module.exports = router;