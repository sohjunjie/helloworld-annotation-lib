package org.example.loader;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

@Slf4j
public class ClassPathResourceLoader implements ResourceLoader {

    @Override
    public Resource getResource(String path) {
        log.info("Getting classpath resource {}", path);
        Resource resource = new ClassPathResource(path);
        if(!resource.exists()) {
            return null;
        }
        return resource;
    }

}
