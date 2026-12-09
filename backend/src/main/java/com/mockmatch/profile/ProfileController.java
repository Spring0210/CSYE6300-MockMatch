package com.mockmatch.profile;

import com.mockmatch.auth.CurrentUser;
import com.mockmatch.profile.ProfileDtos.AddSlotRequest;
import com.mockmatch.profile.ProfileDtos.SlotView;
import com.mockmatch.profile.ProfileDtos.UpdateProfileRequest;
import com.mockmatch.user.UserView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Manages the current user's own profile and availability slots. */
@RestController
@RequestMapping("/api/me")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping
    public UserView me(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        return profiles.me(me.id());
    }

    @PutMapping("/profile")
    public UserView update(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me,
                           @RequestBody UpdateProfileRequest req) {
        return profiles.update(me.id(), req);
    }

    @GetMapping("/availability")
    public List<SlotView> slots(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me) {
        return profiles.listSlots(me.id());
    }

    @PostMapping("/availability")
    @ResponseStatus(HttpStatus.CREATED)
    public SlotView addSlot(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me,
                            @Valid @RequestBody AddSlotRequest req) {
        return profiles.addSlot(me.id(), req.start());
    }

    @DeleteMapping("/availability/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSlot(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser me, @PathVariable Long id) {
        profiles.deleteSlot(me.id(), id);
    }
}
