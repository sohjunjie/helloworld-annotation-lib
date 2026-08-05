package org.example.autoconfig;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.Aspects;
import org.example.annotation.ActionLoggingAspect;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@EnableConfigurationProperties
public class AspectSetupAutoConfiguration implements InitializingBean {

    @Override
    public void afterPropertiesSet() {
        try {
            Aspects.aspectOf(ActionLoggingAspect.class);
            log.info("aspect has started");
        } catch (Exception e) {
            log.warn("ActionLoggingAspect aspectOf initialization deferred or not woven via AspectJ compiler: {}", e.getMessage());
        }
    }

}
