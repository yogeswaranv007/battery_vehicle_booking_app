package com.bvbs.config;

import com.bvbs.entity.Location;
import com.bvbs.entity.User;
import com.bvbs.repository.LocationRepository;
import com.bvbs.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final LocationRepository locationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:admin@bitsathy.ac.in}")
    private String adminEmail;

    @Value("${app.admin.password:Admin@123}")
    private String adminPassword;

    @Value("${app.admin.name:System Administrator}")
    private String adminName;

    public DataSeeder(UserRepository userRepository, LocationRepository locationRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.locationRepository = locationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedDefaultLocations();
    }

    private void seedAdminUser() {
        if (!userRepository.existsByEmail(adminEmail)) {
            User admin = new User();
            admin.setName(adminName);
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setRole("admin");
            admin.setStatus("active");
            userRepository.save(admin);
            logger.info("✅ Default admin user created successfully: {}", adminEmail);
        }
    }

    private void seedDefaultLocations() {
        if (locationRepository.count() == 0) {
            User admin = userRepository.findByEmail(adminEmail).orElse(null);
            if (admin != null) {
                List<String> locations = Arrays.asList(
                        "Library", "Hostel A", "Hostel B", "Main Gate",
                        "Academic Block", "Admin Block", "Cafeteria", "Sports Complex"
                );
                for (String locName : locations) {
                    Location location = new Location(locName, "Campus location: " + locName, admin);
                    locationRepository.save(location);
                }
                logger.info("✅ Default locations seeded successfully.");
            }
        }
    }
}
