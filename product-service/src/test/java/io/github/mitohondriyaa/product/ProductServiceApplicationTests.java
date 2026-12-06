package io.github.mitohondriyaa.product;

import com.redis.testcontainers.RedisContainer;
import io.github.mitohondriyaa.product.config.TestRedisConfig;
import io.github.mitohondriyaa.product.model.Product;
import io.github.mitohondriyaa.product.repository.OutboxRepository;
import io.github.mitohondriyaa.product.repository.ProductRepository;
import io.github.mitohondriyaa.product.service.OutboxPublisher;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.shaded.org.awaitility.Awaitility;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
@Import(TestRedisConfig.class)
@RequiredArgsConstructor
class ProductServiceApplicationTests {
	static Network network = Network.newNetwork();
	@ServiceConnection
	static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:8")
		.withNetwork(network)
		.withNetworkAliases("mongo");
	@ServiceConnection
	static ConfluentKafkaContainer kafkaContainer = new ConfluentKafkaContainer("confluentinc/cp-kafka:7.4.0")
		.withListener("kafka:19092")
		.withNetwork(network)
		.withNetworkAliases("kafka");
	@SuppressWarnings("resource")
	static GenericContainer<?> schemaRegistryContainer = new GenericContainer<>("confluentinc/cp-schema-registry:7.4.0")
		.withEnv("SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS", "PLAINTEXT://kafka:19092")
		.withEnv("SCHEMA_REGISTRY_LISTENERS", "http://0.0.0.0:8081")
		.withEnv("SCHEMA_REGISTRY_HOST_NAME", "schema-registry")
		.withExposedPorts(8081)
		.withNetwork(network)
		.withNetworkAliases("schema-registry")
		.waitingFor(Wait.forHttp("/subjects"));
	static RedisContainer redisContainer = new RedisContainer("redis:8.0")
		.withExposedPorts(6379)
		.withNetwork(network)
		.withNetworkAliases("redis");
	@LocalServerPort
	Integer port;
	@MockitoBean
	JwtDecoder jwtDecoder;
	final ConsumerFactory<String, Object> consumerFactory;
	final RedisTemplate<String, Object> redisCacheRedisTemplate;
	final ProductRepository productRepository;
	final OutboxRepository outboxRepository;
	final OutboxPublisher outboxPublisher;

	static {
		mongoDBContainer.start();
		kafkaContainer.start();
		schemaRegistryContainer.start();
		redisContainer.start();
	}

	@DynamicPropertySource
	static void dynamicProperties(DynamicPropertyRegistry registry) {
		registry.add("spring.kafka.producer.properties.schema.registry.url",
			() -> "http://localhost:" + schemaRegistryContainer.getMappedPort(8081));
		registry.add("spring.kafka.consumer.properties.schema.registry.url",
			() -> "http://localhost:" + schemaRegistryContainer.getMappedPort(8081));
		registry.add("redis.port",
			() -> redisContainer.getMappedPort(6379));
	}

	@BeforeEach
	void setUp() {
		RestAssured.baseURI = "http://localhost";
		RestAssured.port = port;

		Map<String, Object> realmAccess = new HashMap<>();
		realmAccess.put("roles", List.of("PRODUCT_MANAGER"));

		Jwt jwt = Jwt.withTokenValue("mock-token")
			.header("alg", "none")
			.claim("email", "test@example.com")
			.claim("given_name", "Alexander")
			.claim("family_name", "Sidorov")
			.claim("sub", "h7g3hg383837h7733hf38h37")
			.claim("realm_access", realmAccess)
			.build();

		when(jwtDecoder.decode(anyString())).thenReturn(jwt);
	}

	/**
	 * В тестах планировщик outbox отключён (outbox.scheduling.enabled=false),
	 * поэтому неопубликованные события отправляем в Kafka вручную.
	 * Сначала ждём, пока сервис запишет событие в outbox, затем публикуем
	 * его и проверяем, что запись помечена как опубликованная.
	 */
	private void publishOutbox() {
		Awaitility.await().atMost(Duration.ofSeconds(10))
			.untilAsserted(() -> {
				Assertions.assertFalse(outboxRepository.findAll().isEmpty());
				outboxPublisher.publishPending();
				Assertions.assertTrue(outboxRepository.findAll().stream()
					.allMatch(event -> event.isPublished()));
			});
	}

	private Product newProduct() {
		Product product = new Product();
		product.setSku("SKU-001");
		product.setName("iPhone 16");
		product.setDescription("Just iPhone 16");
		product.setPrice(new BigDecimal(799));
		product.setWarrantyMonths(12);
		return product;
	}

	@Test
	void shouldCreateProduct() {
		String requestBody = """
				{
					"sku": "SKU-001",
					"name": "iPhone 16",
					"description": "Just iPhone 16",
					"price": 799,
					"warrantyMonths": 12
				}
				""";

		String id = RestAssured.given()
			.contentType(ContentType.JSON)
			.header("Authorization", "Bearer mock-token")
			.body(requestBody)
			.when()
			.post("/api/product")
			.then()
			.statusCode(201)
			.body("id", Matchers.notNullValue())
			.body("sku", Matchers.is("SKU-001"))
			.body("name", Matchers.is("iPhone 16"))
			.body("description", Matchers.is("Just iPhone 16"))
			.body("price", Matchers.is(799))
			.body("warrantyMonths", Matchers.is(12))
			.extract()
			.path("id");

		publishOutbox();

		try (Consumer<String, Object> consumer = consumerFactory.createConsumer()) {
			consumer.subscribe(List.of("product-created"));

			ConsumerRecords<String , Object> records =
				KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));

			Assertions.assertFalse(records.isEmpty());
		}

		Assertions.assertTrue(productRepository.existsById(id));
	}

	@Test
	void shouldGetAllProducts() {
		productRepository.save(newProduct());

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.when()
			.get("/api/product")
			.then()
			.statusCode(200)
			.body("content.size()", Matchers.is(1))
			.body("page", Matchers.is(0))
			.body("size", Matchers.is(20))
			.body("totalElements", Matchers.is(1))
			.body("totalPages", Matchers.is(1));
	}

	@Test
	void shouldPaginateProducts() {
		for (int i = 0; i < 5; i++) {
			Product product = newProduct();
			product.setSku("SKU-10" + i);
			productRepository.save(product);
		}

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.queryParam("page", 0)
			.queryParam("size", 2)
			.when()
			.get("/api/product")
			.then()
			.statusCode(200)
			.body("content.size()", Matchers.is(2))
			.body("totalElements", Matchers.is(5))
			.body("totalPages", Matchers.is(3));
	}

	@Test
	void shouldCapPageSize() {
		productRepository.save(newProduct());

		// Клиент просит миллион — сервис отдаёт не больше MAX_PAGE_SIZE (100).
		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.queryParam("size", 1000000)
			.when()
			.get("/api/product")
			.then()
			.statusCode(200)
			.body("size", Matchers.is(100));
	}

	@Test
	public void shouldGetProductById() {
		String id = productRepository.save(newProduct()).getId();

		// Кэш и счётчик теперь в одном Redis: чистим его перед тестом,
		// иначе счётчик обращений переполняется и кэш включается раньше времени.
		redisCacheRedisTemplate.getConnectionFactory()
			.getConnection()
			.serverCommands()
			.flushAll();

		// Ключи кэша и счётчика разведены по префиксам (см. ProductService).
		String cacheKey = "product:cache:" + id;

		for (int i = 0; i < 4; i++) {
			RestAssured.given()
				.header("Authorization", "Bearer mock-token")
				.when()
				.get("/api/product/" + id)
				.then()
				.statusCode(200);

			Assertions.assertFalse(redisCacheRedisTemplate.hasKey(cacheKey));
		}

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.when()
			.get("/api/product/" + id)
			.then()
			.statusCode(200)
			.body("id", Matchers.notNullValue())
			.body("sku", Matchers.is("SKU-001"))
			.body("name", Matchers.is("iPhone 16"))
			.body("description", Matchers.is("Just iPhone 16"))
			.body("price", Matchers.is(799))
			.body("warrantyMonths", Matchers.is(12));

		Assertions.assertTrue(redisCacheRedisTemplate.hasKey(cacheKey));
	}

	@Test
	public void shouldUpdateProductById() {
		String id = productRepository.save(newProduct()).getId();

		String requestBody = """
				{
					"sku": "SKU-001",
					"name": "iPhone 16",
					"description": "Just iPhone 16",
					"price": 699,
					"warrantyMonths": 24
				}
				""";

		RestAssured.given()
			.contentType(ContentType.JSON)
			.header("Authorization", "Bearer mock-token")
			.body(requestBody)
			.when()
			.put("/api/product/" + id)
			.then()
			.statusCode(200)
			.body("id", Matchers.notNullValue())
			.body("sku", Matchers.is("SKU-001"))
			.body("name", Matchers.is("iPhone 16"))
			.body("description", Matchers.is("Just iPhone 16"))
			.body("price", Matchers.is(699))
			.body("warrantyMonths", Matchers.is(24));
	}

	@Test
	public void shouldDeleteProductById() {
		String id = productRepository.save(newProduct()).getId();

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.when()
			.delete("/api/product/" + id)
			.then()
			.statusCode(204);

		publishOutbox();

		try (Consumer<String, Object> consumer = consumerFactory.createConsumer()) {
			consumer.subscribe(List.of("product-deleted"));

			ConsumerRecords<String , Object> records =
				KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(5));

			Assertions.assertFalse(records.isEmpty());
		}

		Assertions.assertFalse(productRepository.existsById(id));
	}

	@Test
	void shouldFindPriceById() {
		String id = productRepository.save(newProduct()).getId();

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.when()
			.get("/api/product/price/" + id)
			.then()
			.statusCode(200)
			.body(Matchers.equalTo("799"));
	}

	@Test
	void shouldSearchBySkuPrefix() {
		productRepository.save(newProduct());

		Product another = newProduct();
		another.setSku("SKU-002");
		another.setName("iPhone 17");
		productRepository.save(another);

		Product other = newProduct();
		other.setSku("XYZ-100");
		other.setName("Samsung");
		productRepository.save(other);

		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.queryParam("prefix", "SKU")
			.when()
			.get("/api/product/search")
			.then()
			.statusCode(200)
			.body("content.size()", Matchers.is(2))
			.body("totalElements", Matchers.is(2));
	}

	@Test
	void shouldReturnNotFoundForUnknownProduct() {
		RestAssured.given()
			.header("Authorization", "Bearer mock-token")
			.when()
			.get("/api/product/000000000000000000000000")
			.then()
			.statusCode(404);
	}

	@AfterEach
	void tearDown() {
		productRepository.deleteAll();
		outboxRepository.deleteAll();
	}

	@AfterAll
	static void stopContainers() {
		mongoDBContainer.stop();
		kafkaContainer.stop();
		schemaRegistryContainer.stop();
		redisContainer.stop();
		network.close();
	}
}
