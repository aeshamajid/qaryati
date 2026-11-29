
package com.qaryati.village;

import com.qaryati.audit.AuditLog;
import com.qaryati.audit.AuditLogRepository;
import com.qaryati.governorate.Governorate;
import com.qaryati.governorate.GovernorateRepository;
import com.qaryati.user.User;
import com.qaryati.user.UserRepository;
import com.qaryati.villagename.VillageNameRequest;
import com.qaryati.villagename.VillageNameResponse;
import com.qaryati.villagename.VillageNameService;
import com.qaryati.nearbyplace.NearbyPlaceRequest;
import com.qaryati.nearbyplace.NearbyPlaceResponse;
import com.qaryati.nearbyplace.NearbyPlaceService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CoreAuditIntegrationTest {

    @Autowired
    private VillageService villageService;

    @Autowired
    private VillageNameService villageNameService;

    @Autowired
    private NearbyPlaceService nearbyPlaceService;

    @Autowired
    private VillageRepository villageRepository;

    @Autowired
    private GovernorateRepository governorateRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private final JsonMapper jsonMapper = new JsonMapper();

    private Long governorateId;
    private Long actorId;
    private Long sourceId;

    @BeforeEach
    void setUp() {

        String uniqueId = UUID.randomUUID().toString();

        Governorate governorate = new Governorate();
        governorate.setNameAr("محافظة اختبار " + uniqueId);
        governorate.setNameEn("Test Governorate");

        governorateId = governorateRepository
                .saveAndFlush(governorate)
                .getId();

        User actor = new User();

        actor.setFullName("Core Audit Test User");
        actor.setEmail("audit-" + uniqueId + "@example.com");
        actor.setPasswordHash(
                passwordEncoder.encode("TestPassword123!")
        );
        actor.setRole("ADMIN");
        actor.setActive(true);

        actor = userRepository.saveAndFlush(actor);
        actorId = actor.getId();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        actor.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );

        sourceId = jdbcTemplate.queryForObject(
                """
                INSERT INTO sources (title, publisher, source_type)
                VALUES (?, ?, ?)
                RETURNING id
                """,
                Long.class,
                "Audit Test Source " + uniqueId,
                "Test Publisher",
                "GOVERNMENT_REPORT"
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private VillageRequest villageRequest(
            String nameAr,
            String nameEn
    ) {
        return new VillageRequest(
                governorateId,
                nameAr,
                nameEn,
                null,
                sourceId,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    private VillageResponse createTestVillage() {
        return villageService.createVillage(
                villageRequest(
                        "قرية اختبار",
                        "Test Village"
                )
        );
    }

    private AuditLog findAudit(
            String entityType,
            Long entityId,
            String action
    ) {
        entityManager.flush();
        entityManager.clear();

        List<AuditLog> matchingLogs = auditLogRepository
                .findByEntityTypeAndEntityId(entityType, entityId)
                .stream()
                .filter(log -> action.equals(log.getAction()))
                .toList();

        assertEquals(1, matchingLogs.size());

        AuditLog log = matchingLogs.get(0);

        assertEquals(actorId, log.getActorUserId());
        assertEquals(entityType, log.getEntityType());
        assertEquals(entityId, log.getEntityId());
        assertEquals(action, log.getAction());
        assertNotNull(log.getCreatedAt());

        return log;
    }

    // 1. Village creation audit

    @Test
    void shouldPersistVillageCreationAudit() {

        VillageResponse village = createTestVillage();

        AuditLog log = findAudit(
                "VILLAGE",
                village.id(),
                "CREATE"
        );

        assertNull(log.getOldValues());
        assertNotNull(log.getNewValues());

        var newValues = jsonMapper.readTree(log.getNewValues());

        assertEquals(village.id().longValue(),
                newValues.get("id").asLong());

        assertEquals("قرية اختبار",
                newValues.get("nameAr").asText());

        assertEquals("PENDING",
                newValues.get("verificationStatus").asText());
    }

    // 2. Village update audit and verification reset

    @Test
    void shouldPersistVillageUpdateAuditAndResetVerification() {

        VillageResponse created = createTestVillage();

        Village village = villageRepository
                .findById(created.id())
                .orElseThrow();

        village.setVerificationStatus("VERIFIED");

        villageRepository.saveAndFlush(village);

        VillageResponse updated = villageService.updateVillage(
                created.id(),
                villageRequest(
                        "قرية معدلة",
                        "Updated Village"
                )
        );

        assertEquals("PENDING", updated.verificationStatus());

        AuditLog log = findAudit(
                "VILLAGE",
                created.id(),
                "UPDATE"
        );

        assertNotNull(log.getOldValues());
        assertNotNull(log.getNewValues());

        var oldValues = jsonMapper.readTree(log.getOldValues());
        var newValues = jsonMapper.readTree(log.getNewValues());

        assertEquals("قرية اختبار",
                oldValues.get("nameAr").asText());

        assertEquals("VERIFIED",
                oldValues.get("verificationStatus").asText());

        assertEquals("قرية معدلة",
                newValues.get("nameAr").asText());

        assertEquals("PENDING",
                newValues.get("verificationStatus").asText());

        assertEquals(
                "PENDING",
                villageRepository.findById(created.id())
                        .orElseThrow()
                        .getVerificationStatus()
        );
    }

    // 3. Village deletion audit

    @Test
    void shouldPersistVillageDeletionAudit() {

        VillageResponse village = createTestVillage();

        villageService.deleteVillage(village.id());

        AuditLog log = findAudit(
                "VILLAGE",
                village.id(),
                "DELETE"
        );

        assertNotNull(log.getOldValues());
        assertNull(log.getNewValues());

        var oldValues = jsonMapper.readTree(log.getOldValues());

        assertEquals(
                village.id().longValue(),
                oldValues.get("id").asLong()
        );

        assertEquals("قرية اختبار",
                oldValues.get("nameAr").asText());

        assertFalse(
                villageRepository.existsById(village.id())
        );
    }

    // 4. Alternative village name audit

    @Test
    void shouldPersistVillageNameCreationAudit() {

        VillageResponse village = createTestVillage();

        VillageNameResponse name =
                villageNameService.createVillageName(
                        new VillageNameRequest(
                                village.id(),
                                "اسم بديل تجريبي",
                                "ALTERNATIVE",
                                sourceId
                        )
                );

        AuditLog log = findAudit(
                "VILLAGE_NAME",
                name.id(),
                "CREATE"
        );

        assertNull(log.getOldValues());
        assertNotNull(log.getNewValues());

        var newValues = jsonMapper.readTree(log.getNewValues());

        assertEquals("اسم بديل تجريبي",
                newValues.get("name").asText());

        assertEquals(village.id().longValue(),
                newValues.get("villageId").asLong());

        assertEquals("PENDING",
                newValues.get("verificationStatus").asText());
    }

    // 5. Nearby place creation audit

    @Test
    void shouldPersistNearbyPlaceCreationAudit() {

        VillageResponse village = createTestVillage();

        NearbyPlaceResponse place =
                nearbyPlaceService.createNearbyPlace(
                        new NearbyPlaceRequest(
                                village.id(),
                                null,
                                "Test Nearby Place",
                                "OTHER",
                                "NORTH",
                                new BigDecimal("2.50"),
                                sourceId
                        )
                );

        AuditLog log = findAudit(
                "NEARBY_PLACE",
                place.id(),
                "CREATE"
        );

        assertNull(log.getOldValues());
        assertNotNull(log.getNewValues());

        var newValues = jsonMapper.readTree(log.getNewValues());

        assertEquals("Test Nearby Place",
                newValues.get("placeName").asText());

        assertEquals(village.id().longValue(),
                newValues.get("villageId").asLong());

        assertEquals("PENDING",
                newValues.get("verificationStatus").asText());
    }

    // 6. Failed operations must not generate audit records

    @Test
    void shouldNotPersistAuditForInvalidVillageCreation() {

        long before = auditLogRepository.count();

        VillageRequest invalidRequest = new VillageRequest(
                -1L,
                "قرية غير صالحة",
                "Invalid Village",
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> villageService.createVillage(invalidRequest)
        );

        assertEquals(400, exception.getStatusCode().value());

        entityManager.flush();

        assertEquals(before, auditLogRepository.count());
    }
}
