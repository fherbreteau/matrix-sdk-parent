package io.github.fherbreteau.matrix_client.core.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CustomizedClassLoader extends URLClassLoader {
    private Map<String, Class<?>[]> serviceImplementations = new HashMap<>();

    public CustomizedClassLoader() {
        super(new URL[0], CustomizedClassLoader.class.getClassLoader());
    }

    public void registerServiceImplementations(Class<?> serviceInterface, Class<?>... implementations) {
        serviceImplementations.put("META-INF/services/" + serviceInterface.getName(), implementations);
    }

    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
        if (serviceImplementations.containsKey(name)) {
            Class<?>[] implementingClasses = serviceImplementations.get(name);
            if (implementingClasses == null) {
                return Collections.emptyEnumeration();
            }
            URL url = URL.of(URI.create("foo://bar:99/foobar"), new URLStreamHandler() {
                @Override
                protected URLConnection openConnection(URL u) {
                    return new URLConnection(u) {
                        @Override
                        public void connect() {
                            // Not used
                        }

                        @Override
                        public InputStream getInputStream() throws IOException {
                            return new ByteArrayInputStream(Stream.of(implementingClasses).map(Class::getName)
                                    .collect(Collectors.joining("\n")).getBytes());
                        }
                    };
                }
            });

            return new Enumeration<>() {
                boolean hasNext = true;

                @Override
                public boolean hasMoreElements() {
                    return hasNext;
                }

                @Override
                public URL nextElement() {
                    hasNext = false;
                    return url;
                }
            };
        }
        return super.getResources(name);
    }

}
