package vn.edu.hcmut.smartpc.modules.pcbuilder.configuration;

import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.PcBuilderRequestIdFilter;

@Configuration(proxyBeanMethods = false)
public class PcBuilderWebConfiguration {
    @Bean
    public FilterRegistrationBean<PcBuilderRequestIdFilter> pcBuilderRequestIdFilter() {
        var registration = new FilterRegistrationBean<>(new PcBuilderRequestIdFilter());
        registration.addUrlPatterns("/api/v1/builds", "/api/v1/builds/*",
                "/api/v1/admin/compatibility-rules", "/api/v1/admin/compatibility-rules/*");
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 1);
        return registration;
    }
}
