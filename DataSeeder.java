package com.liveshop.config;

import com.liveshop.entity.*;
import com.liveshop.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Seeds demo data on first startup (skipped if users already exist).
 * Toggle with app.seed.enabled (default true).
 *
 * Demo logins (password in parentheses):
 *   ADMIN     admin@liveshop.dev      (admin123)
 *   STREAMER  nova@liveshop.dev       (streamer123)   approved
 *   STREAMER  leo@liveshop.dev        (streamer123)   approved
 *   USER      shopper@liveshop.dev    (user123)
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final StreamerRepository streamerRepository;
    private final ProductRepository productRepository;
    private final StreamRepository streamRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository userRepository, StreamerRepository streamerRepository,
                      ProductRepository productRepository, StreamRepository streamRepository,
                      OrderRepository orderRepository, PasswordEncoder encoder) {
        this.userRepository = userRepository;
        this.streamerRepository = streamerRepository;
        this.productRepository = productRepository;
        this.streamRepository = streamRepository;
        this.orderRepository = orderRepository;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Seed skipped: data already present.");
            return;
        }
        log.info("Seeding demo data...");

        // --- accounts ---
        User admin = user("admin@liveshop.dev", "admin123", "Platform Admin", Role.ADMIN);
        User novaUser = user("nova@liveshop.dev", "streamer123", "Nova Chen", Role.STREAMER);
        User leoUser = user("leo@liveshop.dev", "streamer123", "Leo Martins", Role.STREAMER);
        User shopper = user("shopper@liveshop.dev", "user123", "Sam Shopper", Role.USER);
        userRepository.saveAll(List.of(admin, novaUser, leoUser, shopper));

        Streamer nova = streamer(novaUser, "Nova's Beauty Live",
                "Skincare & beauty hauls, live every week.", true);
        Streamer leo = streamer(leoUser, "Leo's Gadget Lab",
                "Hands-on tech reviews and live drops.", true);
        streamerRepository.saveAll(List.of(nova, leo));

        // --- products ---
        Product p1 = product("Hydra-Glow Serum", "Vitamin C brightening serum, 30ml.",
                "https://picsum.photos/seed/serum/600/600", "29.99", 120);
        Product p2 = product("Velvet Matte Lipstick", "Long-wear lipstick, Ruby Red.",
                "https://picsum.photos/seed/lipstick/600/600", "18.50", 200);
        Product p3 = product("Silk Pillowcase", "Mulberry silk, kind to skin & hair.",
                "https://picsum.photos/seed/pillow/600/600", "39.00", 80);
        Product p4 = product("Jade Roller Set", "Facial roller + gua sha stone.",
                "https://picsum.photos/seed/jade/600/600", "24.00", 150);
        Product p5 = product("Aurora LED Mirror", "Tri-tone lighting vanity mirror.",
                "https://picsum.photos/seed/mirror/600/600", "59.99", 60);

        Product g1 = product("Pulse Wireless Earbuds", "ANC earbuds, 30h battery.",
                "https://picsum.photos/seed/earbuds/600/600", "79.99", 100);
        Product g2 = product("Nimbus Smart Speaker", "Room-filling sound, voice assistant.",
                "https://picsum.photos/seed/speaker/600/600", "119.00", 45);
        Product g3 = product("Flux Fast Charger 65W", "GaN USB-C charger, 3 ports.",
                "https://picsum.photos/seed/charger/600/600", "34.99", 220);
        Product g4 = product("Orbit Smartwatch", "Health tracking + AMOLED display.",
                "https://picsum.photos/seed/watch/600/600", "149.00", 70);
        Product g5 = product("Photon Action Cam", "4K60 waterproof action camera.",
                "https://picsum.photos/seed/camera/600/600", "199.00", 40);
        productRepository.saveAll(List.of(p1, p2, p3, p4, p5, g1, g2, g3, g4, g5));

        Instant now = Instant.now();

        // --- LIVE stream (Nova) with a featured product ---
        Stream live = stream(nova, "Glow-Up Friday: Skincare Drops",
                "Live skincare routine + exclusive launch prices.",
                StreamStatus.LIVE, now.minus(20, ChronoUnit.MINUTES),
                List.of(p1, p2, p3, p4, p5));
        live.setActualStartTime(now.minus(20, ChronoUnit.MINUTES));
        live.setPlaybackUrl("mock://live/stream-live");
        live.setFeaturedProductId(p1.getId());
        streamRepository.save(live);

        // --- SCHEDULED streams ---
        Stream soon = stream(leo, "Gadget Drop: Audio Night",
                "Earbuds, speakers and chargers — live deals.",
                StreamStatus.SCHEDULED, now.plus(2, ChronoUnit.HOURS),
                List.of(g1, g2, g3, g4));
        Stream later = stream(nova, "Self-Care Sunday",
                "Relaxing routines and the tools behind them.",
                StreamStatus.SCHEDULED, now.plus(2, ChronoUnit.DAYS),
                List.of(p3, p4, p5, p1));
        streamRepository.saveAll(List.of(soon, later));

        // --- ENDED (past) stream with stats ---
        Stream past = stream(leo, "Tech Tuesday: Wearables",
                "Smartwatch + action cam deep dive (recorded).",
                StreamStatus.ENDED, now.minus(3, ChronoUnit.DAYS),
                List.of(g4, g5, g1, g3));
        past.setActualStartTime(now.minus(3, ChronoUnit.DAYS));
        past.setEndedAt(now.minus(3, ChronoUnit.DAYS).plus(75, ChronoUnit.MINUTES));
        past.setPeakViewers(342);
        streamRepository.save(past);

        // --- sample orders attributed to streams (powers dashboard stats) ---
        orderRepository.save(order(shopper, past, g4, 1));
        orderRepository.save(order(shopper, past, g1, 2));
        orderRepository.save(order(shopper, live, p1, 1));

        log.info("Seed complete. Admin: admin@liveshop.dev / admin123");
    }

    // ---- builders ----

    private User user(String email, String pw, String name, Role role) {
        User u = new User();
        u.setEmail(email);
        u.setPassword(encoder.encode(pw));
        u.setFullName(name);
        u.setRole(role);
        u.setEnabled(true);
        return u;
    }

    private Streamer streamer(User user, String displayName, String bio, boolean approved) {
        Streamer s = new Streamer();
        s.setUser(user);
        s.setDisplayName(displayName);
        s.setBio(bio);
        s.setApproved(approved);
        return s;
    }

    private Product product(String name, String desc, String img, String price, int stock) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(desc);
        p.setImageUrls(img);
        p.setPrice(new BigDecimal(price));
        p.setStock(stock);
        p.setActive(true);
        return p;
    }

    private Stream stream(Streamer streamer, String title, String desc, StreamStatus status,
                          Instant scheduled, List<Product> products) {
        Stream s = new Stream();
        s.setTitle(title);
        s.setDescription(desc);
        s.setStreamer(streamer);
        s.setStatus(status);
        s.setScheduledStartTime(scheduled);
        int order = 0;
        for (Product p : products) {
            s.getProducts().add(new StreamProduct(s, p, order++));
        }
        return s;
    }

    private Order order(User user, Stream stream, Product product, int qty) {
        Order o = new Order();
        o.setUser(user);
        o.setStream(stream);
        o.setStatus(OrderStatus.PAID);
        o.addItem(new OrderItem(product, qty, product.getPrice()));
        o.setTotal(product.getPrice().multiply(BigDecimal.valueOf(qty)));
        return o;
    }
}
