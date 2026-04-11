package pdl.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pdl.backend.repositories.UserRepository;
import pdl.backend.repositories.CommentRepository;
import pdl.backend.services.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
@EnableAutoConfiguration(exclude = { DataSourceAutoConfiguration.class,
		DataSourceTransactionManagerAutoConfiguration.class, HibernateJpaAutoConfiguration.class })
class BackendApplicationTests {

	@MockitoBean
	private ImageDao imageDAO;
	@MockitoBean
	private UserRepository userRepository;
	@MockitoBean
	private UserService userService;
	@MockitoBean
	private PasswordEncoder passwordEncoder;
	@MockitoBean
	private CommentRepository commentRepository;

	@Test
	void contextLoads() {
	}

}
