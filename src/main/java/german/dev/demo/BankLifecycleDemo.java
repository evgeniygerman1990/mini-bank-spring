package german.dev.demo;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
public class BankLifecycleDemo implements BeanNameAware, ApplicationContextAware {

    private static final Logger log = LoggerFactory.getLogger(BankLifecycleDemo.class);

    private String beanName;
    private String contextId;

    @Override
    public void setBeanName(String name) {
        this.beanName = name;
    }

    @Override
    public void setApplicationContext(ApplicationContext context) {
        this.contextId = context.getId();
    }

    @PostConstruct
    public void onStart() {
        log.info("Демонстрационный бин инициализирован. Имя бина {}, ID контекста {}",
                beanName, contextId);
    }

    @PreDestroy
    public void onStop() {
        log.info("Демонстрационный бин завершает работу");
    }
}
