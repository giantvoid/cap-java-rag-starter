package de.makarevych.caprag;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serves the local UI entry pages without a CDN or a separate UI server. */
@Configuration
public class UiForwardingConfig implements WebMvcConfigurer {

  @Override
  public void addViewControllers(ViewControllerRegistry registry) {
    registry.addRedirectViewController("/", "/index.html");
    registry.addRedirectViewController("/admin", "/admin/index.html");
    registry.addRedirectViewController("/admin/", "/admin/index.html");
    registry.addRedirectViewController("/chat", "/chat/index.html");
    registry.addRedirectViewController("/chat/", "/chat/index.html");
  }
}
