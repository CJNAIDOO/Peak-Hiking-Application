require('dotenv').config();
const express = require('express');
const cors = require('cors');

const app = express();
app.use(cors());
app.use(express.json());

//health check
app.get('/', (req, res) => {
    res.json({ status: 'Peak API is running' });
});

//add authRoutes
const authRoutes = require('./routes/authRoutes');
app.use('/api/auth', authRoutes);

//add trailsRoutes
const trailsRoutes = require('./routes/trailsRoutes');
app.use('/api/trails', trailsRoutes);

//add hikesRoutes (Part 3: hikes synced from the app, owned per user)
const hikesRoutes = require('./routes/hikesRoutes');
app.use('/api/hikes', hikesRoutes);

//add userRoutes (Part 3: per-user profile stats)
const userRoutes = require('./routes/userRoutes');
app.use('/api/users', userRoutes);

//add global error handler
const errorHandler = require('./middleware/errorHandler');
app.use(errorHandler);

const PORT = process.env.PORT || 4000;
app.listen(PORT, () => {
    console.log(`Peak API listening on port ${PORT}`);
});