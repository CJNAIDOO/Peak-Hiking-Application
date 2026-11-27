const express = require('express');
const router = express.Router();

const { protect } = require('../middleware/authMiddleware');
const { getTrails, toggleBookmark, getMyBookmarks } = require('../controllers/trailsController');

router.get('/', protect, getTrails);
router.get('/bookmarks', protect, getMyBookmarks);
router.post('/:trailId/bookmark', protect, toggleBookmark);

module.exports = router;