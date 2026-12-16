package by.burdo.distcomp.discussion.kafka;

import by.burdo.distcomp.discussion.service.PostService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PostCommandHandlerTest {

    @Test
    void unexpectedFailureIsAnsweredWithInternalError() {
        PostService postService = mock(PostService.class);
        when(postService.findById(any())).thenThrow(new IllegalStateException("Cassandra is down"));
        PostCommandHandler handler = new PostCommandHandler(postService);

        PostReply reply = handler.handle(new PostCommand(PostOperation.FIND_BY_ID, 1L, null, null, null));

        assertThat(reply.status()).isEqualTo(500);
        assertThat(reply.error().errorCode()).isEqualTo(50001);
        assertThat(reply.posts()).isEmpty();
    }
}
