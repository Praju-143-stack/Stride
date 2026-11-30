package com.virtualrun.platform.community;

import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the 7 dynamic Community Impact categories idempotently and initializes starter activities
 * only when the community_activities table is empty.
 */
@Component
public class CommunityBootstrapRunner implements CommandLineRunner {

    private final ActivityCategoryRepository categoryRepository;
    private final CommunityActivityRepository activityRepository;

    public CommunityBootstrapRunner(
            ActivityCategoryRepository categoryRepository,
            CommunityActivityRepository activityRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.activityRepository = activityRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ActivityCategory plantation = ensureCategory("PLANTATION_DRIVES", "Plantation Drives",
                "Community sapling planting drives to expand urban and trail canopy.", 1);
        ActivityCategory river = ensureCategory("RIVER_CLEANING", "River Cleaning Events",
                "Volunteer riverfront cleanup initiatives with safety supervision.", 2);
        ActivityCategory lake = ensureCategory("LAKE_CLEANING", "Lake Cleaning Drives",
                "Shoreline restoration and plastic removal around local lakes.", 3);
        ensureCategory("PARK_CLEANING", "Park and Public Space Cleaning",
                "Neighborhood park, running trail, and public space cleanup drives.", 4);
        ensureCategory("TREE_CARE", "Tree Care and Maintenance",
                "Watering, mulching, and stewardship for newly planted saplings.", 5);
        ensureCategory("AWARENESS_CAMPAIGNS", "Environmental Awareness Campaigns",
                "Eco-education plogging walks and sustainability outreach events.", 6);
        ensureCategory("COMMUNITY_VOLUNTEERING", "Community Volunteering",
                "Support stations, race-day zero-waste sorting, and civic volunteering.", 7);

        if (activityRepository.count() == 0) {
            seedStarterActivities(plantation, river, lake);
        }
    }

    private ActivityCategory ensureCategory(String code, String name, String description, int order) {
        return categoryRepository.findByCode(code).orElseGet(() -> {
            ActivityCategory cat = new ActivityCategory();
            cat.setCode(code);
            cat.setName(name);
            cat.setDescription(description);
            cat.setDisplayOrder(order);
            return categoryRepository.save(cat);
        });
    }

    private void seedStarterActivities(
            ActivityCategory plantation,
            ActivityCategory river,
            ActivityCategory lake
    ) {
        CommunityActivity a1 = new CommunityActivity();
        a1.setCategory(plantation);
        a1.setTitle("Green Trail Sapling Plantation Drive");
        a1.setDescription("Join fellow StridePulse runners after your morning 5K to plant native saplings along the greenway corridor. Tools and saplings are provided on site.");
        a1.setActivityDate(LocalDate.now().plusDays(12));
        a1.setStartTime("07:30");
        a1.setLocation("Cubbon Greenway East Gate, Bengaluru");
        a1.setMeetingPoint("East Trailhead Pavilion");
        a1.setSafetyInstructions("Wear closed-toe running shoes, bring reusable hydration, and use gardening gloves provided at check-in.");
        a1.setOrganizerName("StridePulse Green Collective");
        a1.setOrganizerContact("green@stridepulse.local");
        a1.setImagePath("assets/images/event-trail.jpg");
        a1.setMaxCapacity(60);
        a1.setLatitude(12.9763);
        a1.setLongitude(77.5929);
        a1.setStatus(ActivityStatus.OPEN);
        a1.setFeatured(true);

        CommunityActivity a2 = new CommunityActivity();
        a2.setCategory(river);
        a2.setTitle("Vrishabhavathi Riverbank Restoration & Cleanup");
        a2.setDescription("Structured riverbank cleanup targeting shoreline plastics and recyclables near community running paths.");
        a2.setActivityDate(LocalDate.now().plusDays(19));
        a2.setStartTime("07:00");
        a2.setLocation("Kengeri Riverfront Park, Bengaluru");
        a2.setWaterBodyName("Vrishabhavathi River Corridor");
        a2.setMeetingPoint("North Footbridge Check-in Tent");
        a2.setSafetyInstructions(
                "Wear appropriate footwear and protective gloves.\n"
                        + "Follow organizer instructions.\n"
                        + "Avoid entering unsafe water.\n"
                        + "Do not handle hazardous waste without trained supervision."
        );
        a2.setOrganizerName("CleanWaters Volunteers");
        a2.setOrganizerContact("cleanwaters@stridepulse.local");
        a2.setImagePath("assets/images/event-coastal.jpg");
        a2.setMaxCapacity(45);
        a2.setLatitude(12.9078);
        a2.setLongitude(77.4820);
        a2.setStatus(ActivityStatus.UPCOMING);
        a2.setFeatured(true);

        CommunityActivity a3 = new CommunityActivity();
        a3.setCategory(lake);
        a3.setTitle("Sankey Lakefront Shore Cleanup");
        a3.setDescription("Morning plogging and shoreline sorting effort around the 2.5K lake loop.");
        a3.setActivityDate(LocalDate.now().plusDays(25));
        a3.setStartTime("06:45");
        a3.setLocation("Sankey Tank Promenade, Bengaluru");
        a3.setWaterBodyName("Sankey Lake");
        a3.setMeetingPoint("Main Promenade Gate");
        a3.setSafetyInstructions(
                "Wear appropriate footwear and protective gloves.\n"
                        + "Follow organizer instructions.\n"
                        + "Avoid entering unsafe water.\n"
                        + "Do not handle hazardous waste without trained supervision."
        );
        a3.setOrganizerName("Lakeshore Runners");
        a3.setOrganizerContact("lakeshore@stridepulse.local");
        a3.setImagePath("assets/images/event-coastal.jpg");
        a3.setMaxCapacity(50);
        a3.setLatitude(13.0085);
        a3.setLongitude(77.5736);
        a3.setStatus(ActivityStatus.UPCOMING);
        a3.setFeatured(false);

        activityRepository.saveAll(List.of(a1, a2, a3));
    }
}
