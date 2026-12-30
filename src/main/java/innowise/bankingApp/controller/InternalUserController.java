
package innowise.bankingApp.controller;

import innowise.bankingApp.model.dto.request.CreateUserDto;
import innowise.bankingApp.model.dto.response.ResponseUserDto;
import innowise.bankingApp.repository.UserRepository;
import innowise.bankingApp.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalUserController {

    private final UserRepository users;
    private final UserService userService;

    @GetMapping("/internal/users/{id}")
    public ResponseEntity<UserStatus> getUserStatus(@PathVariable Long id) {
        return users.findById(id)
                .map(user -> ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .body(new UserStatus(user.isActive())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/internal/users/{id}/details")
    public ResponseEntity<ResponseUserDto> getUserDetails(@PathVariable Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(userService.getUser(id));
    }

    @GetMapping("/internal/users/by-email")
    public ResponseEntity<ResponseUserDto> getUserByEmail(@RequestParam String email) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(userService.getUserByEmail(email));
    }

    /** First step of registration in API Gateway. */
    @PostMapping("/internal/users")
    public ResponseEntity<ResponseUserDto> createUser(@Valid @RequestBody CreateUserDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createNewUser(dto));
    }

    /** Undoes the first step when saving credentials in Auth Service fails. */
    @DeleteMapping("/internal/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    public record UserStatus(boolean active) {
    }
}
