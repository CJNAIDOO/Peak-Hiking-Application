const Hike = require('../models/Hike');
const { calculateStats } = require('../utils/statsCalculator');

// GET /api/users/me/stats - profile stats for the logged-in user only
const getMyStats = async (req, res, next) => {
    try {
        //The user comes from the verified JWT (protect middleware), never from the URL or body,
        //so each user can only ever see their own stats.
        const hikes = await Hike.findByUser(req.user.userId);
        const stats = calculateStats(hikes);

        console.log(`[stats] user ${req.user.userId}: ${stats.totalHikes} hike(s)`);
        res.status(200).json({ stats });
    } catch (error) {
        next(error);
    }
};

module.exports = { getMyStats };