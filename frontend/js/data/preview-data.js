/**
 * CLEARLY LABELED DEMO DATA
 * ---------------------------------------------------------------------------
 * Used ONLY when the Spring Boot backend (http://localhost:8080) is unreachable,
 * so the user can explore the interface while seeing an explicit DEMO DATA notice.
 * Never presented as real participant achievements or live MySQL data.
 */

function makeProofSvgDataUrl({ runner, eventTitle, distanceKm, duration, pace, date }) {
    const svg = `
<svg xmlns="http://www.w3.org/2000/svg" width="520" height="320" viewBox="0 0 520 320">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="#101114"/>
      <stop offset="100%" stop-color="#181A1F"/>
    </linearGradient>
  </defs>
  <rect width="520" height="320" rx="16" fill="url(#bg)"/>
  <rect x="20" y="20" width="480" height="280" rx="12" fill="none" stroke="#2F8CFF" stroke-opacity="0.35" stroke-width="2"/>
  <text x="38" y="54" fill="#FF7628" font-family="Arial, sans-serif" font-size="13" font-weight="bold">DEMO GPS TELEMETRY</text>
  <text x="38" y="84" fill="#F8FAFC" font-family="Arial, sans-serif" font-size="20" font-weight="bold">${eventTitle}</text>
  <text x="38" y="108" fill="#A1A7B3" font-family="Arial, sans-serif" font-size="14">${runner} · ${date}</text>
  <path d="M48 220 C110 155, 165 235, 225 170 C285 110, 355 205, 468 135" fill="none" stroke="#FF7628" stroke-width="5" stroke-linecap="round"/>
  <circle cx="48" cy="220" r="6" fill="#22C55E"/>
  <circle cx="468" cy="135" r="6" fill="#2F8CFF"/>
  <rect x="38" y="242" width="136" height="44" rx="8" fill="#101114"/>
  <text x="50" y="260" fill="#A1A7B3" font-family="Arial, sans-serif" font-size="11">DISTANCE</text>
  <text x="50" y="278" fill="#F8FAFC" font-family="Arial, sans-serif" font-size="15" font-weight="bold">${distanceKm} km</text>
  <rect x="190" y="242" width="136" height="44" rx="8" fill="#101114"/>
  <text x="202" y="260" fill="#A1A7B3" font-family="Arial, sans-serif" font-size="11">DURATION</text>
  <text x="202" y="278" fill="#F8FAFC" font-family="Arial, sans-serif" font-size="15" font-weight="bold">${duration}</text>
  <rect x="342" y="242" width="136" height="44" rx="8" fill="#101114"/>
  <text x="354" y="260" fill="#A1A7B3" font-family="Arial, sans-serif" font-size="11">AVG PACE</text>
  <text x="354" y="278" fill="#2F8CFF" font-family="Arial, sans-serif" font-size="15" font-weight="bold">${pace}</text>
</svg>`.trim();
    return `data:image/svg+xml;charset=utf-8,${encodeURIComponent(svg)}`;
}

export const PREVIEW_DATA = {
    sourceLabel: "DEMO DATA",
    landingTotals: {
        registeredRunners: 1480,
        totalDistanceKm: 18420,
        activeEvents: 4
    },
    participant: {
        id: 101,
        fullName: "Aarav Mehta (Demo)",
        email: "demo.runner@stridepulse.local",
        city: "Bengaluru",
        role: "PARTICIPANT",
        joinedDate: "2026-08-12",
        streakDays: 9,
        weeklyDistances: [
            { day: "Mon", km: 5.4 },
            { day: "Tue", km: 0.0 },
            { day: "Wed", km: 8.2 },
            { day: "Thu", km: 6.1 },
            { day: "Fri", km: 0.0 },
            { day: "Sat", km: 10.1 },
            { day: "Sun", km: 12.5 }
        ]
    },
    events: [
        {
            id: 1,
            title: "Coastal Horizon Virtual Run",
            subtitle: "Endurance Series",
            description: "Run any coastal road, park loop, or treadmill route and submit GPS watch proof for verification.",
            startDate: "2026-11-15",
            endDate: "2026-12-20",
            status: "OPEN",
            participantsCount: 412,
            distances: ["5K", "10K", "21.1K"],
            image: "assets/images/event-coastal.jpg"
        },
        {
            id: 2,
            title: "Midnight City Lights 10K",
            subtitle: "Urban Night Sprint",
            description: "Fast evening 5K or 10K city challenge ranked automatically on verified finish durations.",
            startDate: "2026-11-20",
            endDate: "2026-12-10",
            status: "OPEN",
            participantsCount: 289,
            distances: ["5K", "10K"],
            image: "assets/images/event-night.jpg"
        },
        {
            id: 3,
            title: "Ridge Crest Trail & Half",
            subtitle: "Mountain Elevation Challenge",
            description: "Conquer elevation gain on trails or hills and unlock the verified finisher certificate.",
            startDate: "2026-12-01",
            endDate: "2027-01-31",
            status: "UPCOMING",
            participantsCount: 174,
            distances: ["10K", "21.1K", "42.2K"],
            image: "assets/images/event-trail.jpg"
        },
        {
            id: 4,
            title: "Autumn Park Qualifier",
            subtitle: "Community 5K & 10K",
            description: "Closed qualifier season with verified rankings and archived completion certificates.",
            startDate: "2026-10-01",
            endDate: "2026-10-31",
            status: "CLOSED",
            participantsCount: 530,
            distances: ["5K", "10K"],
            image: "assets/images/event-trail.jpg"
        }
    ],
    registrations: [
        {
            registrationId: 5001,
            eventId: 1,
            eventTitle: "Coastal Horizon Virtual Run",
            selectedDistance: "10K",
            registeredAt: "2026-11-16",
            eventWindow: "2026-11-15 – 2026-12-20"
        },
        {
            registrationId: 5002,
            eventId: 2,
            eventTitle: "Midnight City Lights 10K",
            selectedDistance: "5K",
            registeredAt: "2026-11-21",
            eventWindow: "2026-11-20 – 2026-12-10"
        }
    ],
    participantRuns: [
        {
            id: 9001,
            eventId: 4,
            eventTitle: "Autumn Park Qualifier",
            category: "10K",
            distanceKm: 10.12,
            duration: "00:48:24",
            durationSeconds: 2904,
            pace: "4:47 /km",
            runDate: "2026-10-24",
            status: "APPROVED",
            certificateCode: "SP-2026-09001",
            reviewNote: "GPS pace and distance verified (DEMO).",
            proofUrl: makeProofSvgDataUrl({
                runner: "Aarav Mehta (Demo)",
                eventTitle: "Autumn Park Qualifier",
                distanceKm: "10.12",
                duration: "00:48:24",
                pace: "4:47 /km",
                date: "2026-10-24"
            })
        },
        {
            id: 9002,
            eventId: 1,
            eventTitle: "Coastal Horizon Virtual Run",
            category: "10K",
            distanceKm: 10.05,
            duration: "00:46:50",
            durationSeconds: 2810,
            pace: "4:40 /km",
            runDate: "2026-11-23",
            status: "PENDING",
            certificateCode: null,
            reviewNote: "Awaiting administrator review (DEMO).",
            proofUrl: makeProofSvgDataUrl({
                runner: "Aarav Mehta (Demo)",
                eventTitle: "Coastal Horizon Virtual Run",
                distanceKm: "10.05",
                duration: "00:46:50",
                pace: "4:40 /km",
                date: "2026-11-23"
            })
        }
    ],
    leaderboard: [
        {
            rank: 1,
            runnerName: "Elena Vance",
            city: "Seattle",
            eventId: 1,
            eventTitle: "Coastal Horizon Virtual Run",
            category: "10K",
            distanceKm: 10.04,
            duration: "00:41:18",
            pace: "4:07 /km",
            verifiedDate: "2026-11-22"
        },
        {
            rank: 2,
            runnerName: "Marcus Chen",
            city: "Singapore",
            eventId: 1,
            eventTitle: "Coastal Horizon Virtual Run",
            category: "10K",
            distanceKm: 10.10,
            duration: "00:43:05",
            pace: "4:16 /km",
            verifiedDate: "2026-11-21"
        },
        {
            rank: 3,
            runnerName: "Sofia Alvarez",
            city: "Madrid",
            eventId: 1,
            eventTitle: "Coastal Horizon Virtual Run",
            category: "10K",
            distanceKm: 10.02,
            duration: "00:44:49",
            pace: "4:28 /km",
            verifiedDate: "2026-11-24"
        },
        {
            rank: 4,
            runnerName: "Aarav Mehta (Demo)",
            city: "Bengaluru",
            eventId: 4,
            eventTitle: "Autumn Park Qualifier",
            category: "10K",
            distanceKm: 10.12,
            duration: "00:48:24",
            pace: "4:47 /km",
            verifiedDate: "2026-10-25"
        }
    ],
    certificates: [
        {
            id: 1,
            certificateNumber: "SP-2026-09001",
            issueDate: "2026-10-25",
            participantName: "Aarav Mehta (Demo)",
            eventTitle: "Autumn Park Qualifier",
            category: "10K",
            distanceKm: 10.12,
            officialDuration: "00:48:24",
            runDate: "2026-10-24",
            completionDate: "2026-10-24"
        }
    ]
};
