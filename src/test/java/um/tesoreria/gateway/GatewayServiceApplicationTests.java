package um.tesoreria.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.cloud.consul.enabled=false",
		"spring.cloud.discovery.enabled=false",
		"spring.cloud.gateway.server.webflux.discovery.locator.enabled=false"
})
class GatewayServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
