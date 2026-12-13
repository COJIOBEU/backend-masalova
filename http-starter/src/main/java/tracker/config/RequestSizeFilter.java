package tracker.config;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RequestSizeFilter extends OncePerRequestFilter {

    private static final int MAX_BODY_SIZE = 1_000_000;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String method = request.getMethod();

        if (!method.equals("POST")
                && !method.equals("PUT")
                && !method.equals("PATCH")
                && !method.equals("DELETE")) {
            filterChain.doFilter(request, response);
            return;
        }

        if (request.getContentLengthLong() > MAX_BODY_SIZE) {
            sendTooLargeResponse(response);
            return;
        }

        byte[] body = request.getInputStream()
                .readNBytes(MAX_BODY_SIZE + 1);

        if (body.length > MAX_BODY_SIZE) {
            sendTooLargeResponse(response);
            return;
        }

        CachedBodyRequest wrappedRequest =
                new CachedBodyRequest(request, body);

        filterChain.doFilter(wrappedRequest, response);
    }

    private void sendTooLargeResponse(HttpServletResponse response)
            throws IOException {

        response.setStatus(413);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        response.getWriter().write(
                "{\"error\":\"Тело запроса слишком большое\"}"
        );
    }

    private static class CachedBodyRequest
            extends HttpServletRequestWrapper {

        private final byte[] body;

        public CachedBodyRequest(
                HttpServletRequest request,
                byte[] body
        ) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {

            ByteArrayInputStream input =
                    new ByteArrayInputStream(body);

            return new ServletInputStream() {

                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    try {
                        if (!isFinished()) {
                            listener.onDataAvailable();
                        }

                        if (isFinished()) {
                            listener.onAllDataRead();
                        }
                    } catch (IOException e) {
                        listener.onError(e);
                    }
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            String encoding = getCharacterEncoding();

            if (encoding == null) {
                encoding = StandardCharsets.UTF_8.name();
            }

            return new BufferedReader(
                    new InputStreamReader(
                            getInputStream(),
                            java.nio.charset.Charset.forName(encoding)
                    )
            );
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
