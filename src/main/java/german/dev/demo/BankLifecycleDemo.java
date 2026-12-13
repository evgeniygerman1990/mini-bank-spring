package german.dev.demo;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("demo")
public class BankLifecycleDemo implements BeanNameAware, ApplicationContextAware {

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
