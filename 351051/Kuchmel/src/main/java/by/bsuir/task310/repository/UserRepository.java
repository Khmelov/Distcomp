package by.bsuir.task310.repository;

import by.bsuir.task310.entity.User;

public interface UserRepository extends CrudRepository<User, Long> {
    boolean existsByLogin(String login);

    boolean existsByLoginAndIdNot(String login, long id);
}
