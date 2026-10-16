# Test configuration

The scaffold uses Mockito's subclass mock maker so ordinary tests do not require JVM agent self-attachment in restricted containers. Current security tests use real Spring beans and MockMvc, not mocks.

If later tests require final/static mocking, configure Mockito's Java agent explicitly according to its documentation instead of relying on runtime self-attachment. This setting affects tests only.
