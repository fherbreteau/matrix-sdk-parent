package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.events.account.AcceptedTerms;
import io.github.fherbreteau.matrix_client.model.events.account.Direct;
import io.github.fherbreteau.matrix_client.model.events.account.FullyRead;
import io.github.fherbreteau.matrix_client.model.events.account.IdentityServer;
import io.github.fherbreteau.matrix_client.model.events.account.IgnoredUserList;
import io.github.fherbreteau.matrix_client.model.events.account.ImagePackRooms;
import io.github.fherbreteau.matrix_client.model.events.account.InvitePermissionConfig;
import io.github.fherbreteau.matrix_client.model.events.account.MarkedUnread;
import io.github.fherbreteau.matrix_client.model.events.account.PushRules;
import io.github.fherbreteau.matrix_client.model.events.account.RecentEmoji;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;
import io.github.fherbreteau.matrix_client.model.events.call.CallAnswer;
import io.github.fherbreteau.matrix_client.model.events.call.CallCandidates;
import io.github.fherbreteau.matrix_client.model.events.call.CallHangup;
import io.github.fherbreteau.matrix_client.model.events.call.CallInvite;
import io.github.fherbreteau.matrix_client.model.events.call.CallNegotiate;
import io.github.fherbreteau.matrix_client.model.events.call.CallReject;
import io.github.fherbreteau.matrix_client.model.events.call.CallSdpStreamMetadataChanged;
import io.github.fherbreteau.matrix_client.model.events.call.CallSelectAnswer;
import io.github.fherbreteau.matrix_client.model.events.e2ee.CrossSigningMaster;
import io.github.fherbreteau.matrix_client.model.events.e2ee.CrossSigningSelfSigning;
import io.github.fherbreteau.matrix_client.model.events.e2ee.CrossSigningUserSigning;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Dummy;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.ForwardedRoomKey;
import io.github.fherbreteau.matrix_client.model.events.e2ee.KeyBackup;
import io.github.fherbreteau.matrix_client.model.events.e2ee.MegolmBackupV1;
import io.github.fherbreteau.matrix_client.model.events.e2ee.MegolmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.OlmV1Encrypted;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKey;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKeyBundle;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKeyRequest;
import io.github.fherbreteau.matrix_client.model.events.e2ee.RoomKeyWithheld;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretRequest;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretSend;
import io.github.fherbreteau.matrix_client.model.events.e2ee.SecretStorageDefaultKey;
import io.github.fherbreteau.matrix_client.model.events.e2ee.UnknownEncrypted;
import io.github.fherbreteau.matrix_client.model.events.ephemeral.Receipt;
import io.github.fherbreteau.matrix_client.model.events.ephemeral.Typing;
import io.github.fherbreteau.matrix_client.model.events.message.AudioMessage;
import io.github.fherbreteau.matrix_client.model.events.message.EmoteMessage;
import io.github.fherbreteau.matrix_client.model.events.message.FileMessage;
import io.github.fherbreteau.matrix_client.model.events.message.ImageMessage;
import io.github.fherbreteau.matrix_client.model.events.message.KeyVerificationRequestMessage;
import io.github.fherbreteau.matrix_client.model.events.message.LocationMessage;
import io.github.fherbreteau.matrix_client.model.events.message.NoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.Reaction;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.ServerNoticeMessage;
import io.github.fherbreteau.matrix_client.model.events.message.Sticker;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.message.UnknownRoomMessage;
import io.github.fherbreteau.matrix_client.model.events.message.VideoMessage;
import io.github.fherbreteau.matrix_client.model.events.policy.PolicyRuleRoom;
import io.github.fherbreteau.matrix_client.model.events.policy.PolicyRuleServer;
import io.github.fherbreteau.matrix_client.model.events.policy.PolicyRuleUser;
import io.github.fherbreteau.matrix_client.model.events.presence.PresenceContent;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceChild;
import io.github.fherbreteau.matrix_client.model.events.space.SpaceParent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Avatar;
import io.github.fherbreteau.matrix_client.model.events.state.room.CanonicalAlias;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.Encryption;
import io.github.fherbreteau.matrix_client.model.events.state.room.GuestAccess;
import io.github.fherbreteau.matrix_client.model.events.state.room.HistoryVisibility;
import io.github.fherbreteau.matrix_client.model.events.state.room.ImagePack;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;
import io.github.fherbreteau.matrix_client.model.events.state.room.Name;
import io.github.fherbreteau.matrix_client.model.events.state.room.PinnedEvents;
import io.github.fherbreteau.matrix_client.model.events.state.room.Policy;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;
import io.github.fherbreteau.matrix_client.model.events.state.room.ServerAcl;
import io.github.fherbreteau.matrix_client.model.events.state.room.ThirdPartyInvite;
import io.github.fherbreteau.matrix_client.model.events.state.room.Tombstone;
import io.github.fherbreteau.matrix_client.model.events.state.room.Topic;
import io.github.fherbreteau.matrix_client.model.events.verification.ReciprocateV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.SasV1VerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.UnknownVerificationStart;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationAccept;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationCancel;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationDone;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationKey;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationMac;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationReady;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationRequest;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;

/** Registers the event mappings shipped with the SDK. */
public final class SdkEventTypeProvider implements EventTypeProvider {

    /** Creates the provider for the SDK's built-in event mappings. */
    public SdkEventTypeProvider() {
        // ignored
    }

    @Override
    public void register(EventRegister register) {
        registerMappings(register);
    }

    /**
     * Registers the default event mappings.
     *
     * @param register the event register to use
     */
    public static void registerMappings(EventRegister register) {
        register.registerEvent("m.room.redaction", Redaction.class);
        register.registerEvent("m.room.message", RoomMessage.class);
        register.registerMessage("m.file", FileMessage.class);
        register.registerMessage("m.emote", EmoteMessage.class);
        register.registerMessage("m.audio", AudioMessage.class);
        register.registerMessage("m.video", VideoMessage.class);
        register.registerMessage("m.server_notice", ServerNoticeMessage.class);
        register.registerMessage("m.image", ImageMessage.class);
        register.registerMessage("m.key.verification.request", KeyVerificationRequestMessage.class);
        register.registerMessage("m.notice", NoticeMessage.class);
        register.registerMessage("m.location", LocationMessage.class);
        register.registerMessage("m.text", TextMessage.class);
        register.registerEvent("m.room.encrypted", Encrypted.class);
        register.registerEvent("m.key.verification.start", VerificationStart.class);
        register.registerVerification(null, UnknownVerificationStart.class);
        register.registerEvent("m.forwarded_room_key", ForwardedRoomKey.class);
        register.registerEvent("m.key_backup", KeyBackup.class);
        register.registerEncrypted("m.olm.v1.curve25519-aes-sha2", OlmV1Encrypted.class);
        register.registerEncrypted(null, UnknownEncrypted.class);
        register.registerEncrypted("m.megolm.v1.aes-sha2", MegolmV1Encrypted.class);
        register.registerEvent("m.megolm_backup.v1", MegolmBackupV1.class);
        register.registerEvent("m.cross_signing.master", CrossSigningMaster.class);
        register.registerEvent("m.cross_signing.user_signing", CrossSigningUserSigning.class);
        register.registerEvent("m.room_key.withheld", RoomKeyWithheld.class);
        register.registerEvent("m.secret.request", SecretRequest.class);
        register.registerEvent("m.room_key_bundle", RoomKeyBundle.class);
        register.registerEvent("m.room_key_request", RoomKeyRequest.class);
        register.registerEvent("m.dummy", Dummy.class);
        register.registerEvent("m.room_key", RoomKey.class);
        register.registerEvent("m.secret_storage.default_key", SecretStorageDefaultKey.class);
        register.registerEvent("m.cross_signing.self_signing", CrossSigningSelfSigning.class);
        register.registerEvent("m.secret.send", SecretSend.class);
        register.registerEvent("m.sticker", Sticker.class);
        register.registerEvent("m.reaction", Reaction.class);
        register.registerMessage(null, UnknownRoomMessage.class);
        register.registerVerification("m.sas.v1", SasV1VerificationStart.class);
        register.registerEvent("m.key.verification.key", VerificationKey.class);
        register.registerEvent("m.key.verification.ready", VerificationReady.class);
        register.registerEvent("m.key.verification.accept", VerificationAccept.class);
        register.registerEvent("m.key.verification.mac", VerificationMac.class);
        register.registerEvent("m.key.verification.request", VerificationRequest.class);
        register.registerVerification("m.reciprocate.v1", ReciprocateV1VerificationStart.class);
        register.registerEvent("m.key.verification.done", VerificationDone.class);
        register.registerEvent("m.key.verification.cancel", VerificationCancel.class);
        register.registerEvent("m.presence", PresenceContent.class);
        register.registerEvent("m.call.reject", CallReject.class);
        register.registerEvent("m.call.candidates", CallCandidates.class);
        register.registerEvent("m.call.hangup", CallHangup.class);
        register.registerEvent("m.call.sdp_stream_metadata_changed", CallSdpStreamMetadataChanged.class);
        register.registerEvent("m.call.select_answer", CallSelectAnswer.class);
        register.registerEvent("m.call.negotiate", CallNegotiate.class);
        register.registerEvent("m.call.invite", CallInvite.class);
        register.registerEvent("m.call.answer", CallAnswer.class);
        register.registerEvent("m.push_rules", PushRules.class);
        register.registerEvent("m.recent_emoji", RecentEmoji.class);
        register.registerEvent("m.invite_permission_config", InvitePermissionConfig.class);
        register.registerEvent("m.fully_read", FullyRead.class);
        register.registerEvent("m.ignored_user_list", IgnoredUserList.class);
        register.registerEvent("m.tag", Tag.class);
        register.registerEvent("m.identity_server", IdentityServer.class);
        register.registerEvent("m.image_pack.rooms", ImagePackRooms.class);
        register.registerEvent("m.direct", Direct.class);
        register.registerEvent("m.marked_unread", MarkedUnread.class);
        register.registerEvent("m.accepted_terms", AcceptedTerms.class);
        register.registerEvent("m.space.child", SpaceChild.class);
        register.registerEvent("m.space.parent", SpaceParent.class);
        register.registerEvent("m.policy.rule.server", PolicyRuleServer.class);
        register.registerEvent("m.policy.rule.room", PolicyRuleRoom.class);
        register.registerEvent("m.policy.rule.user", PolicyRuleUser.class);
        register.registerEvent("m.typing", Typing.class);
        register.registerEvent("m.receipt", Receipt.class);
        register.registerEvent("m.room.history_visibility", HistoryVisibility.class);
        register.registerEvent("m.room.power_levels", PowerLevels.class);
        register.registerEvent("m.room.image_pack", ImagePack.class);
        register.registerEvent("m.room.pinned_events", PinnedEvents.class);
        register.registerEvent("m.room.avatar", Avatar.class);
        register.registerEvent("m.room.encryption", Encryption.class);
        register.registerEvent("m.room.create", Create.class);
        register.registerEvent("m.room.tombstone", Tombstone.class);
        register.registerEvent("m.room.join_rules", JoinRules.class);
        register.registerEvent("m.room.third_party_invite", ThirdPartyInvite.class);
        register.registerEvent("m.room.member", Member.class);
        register.registerEvent("m.room.name", Name.class);
        register.registerEvent("m.room.topic", Topic.class);
        register.registerEvent("m.room.guest_access", GuestAccess.class);
        register.registerEvent("m.room.policy", Policy.class);
        register.registerEvent("m.room.canonical_alias", CanonicalAlias.class);
        register.registerEvent("m.room.server_acl", ServerAcl.class);
    }
}
