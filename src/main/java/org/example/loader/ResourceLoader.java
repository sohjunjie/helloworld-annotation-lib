package org.example.loader;

import org.springframework.core.io.Resource;

public interface ResourceLoader {

    Resource getResource(String path);

}
