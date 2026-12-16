package by.burdo.distcomp.config;

import by.burdo.distcomp.model.Editor;
import by.burdo.distcomp.repository.EditorRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DefaultEditorInitializer implements ApplicationRunner {

    private final EditorRepository editorRepository;
    private final DefaultEditorProperties properties;

    public DefaultEditorInitializer(EditorRepository editorRepository, DefaultEditorProperties properties) {
        this.editorRepository = editorRepository;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (editorRepository.findByLogin(properties.login()).isPresent()) {
            return;
        }
        Editor editor = new Editor();
        editor.setLogin(properties.login());
        editor.setPassword(properties.password());
        editor.setFirstname(properties.firstname());
        editor.setLastname(properties.lastname());
        editorRepository.save(editor);
    }
}
