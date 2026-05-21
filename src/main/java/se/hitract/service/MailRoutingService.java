package se.hitract.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import se.hitract.service.mail.dto.MailRequestDTO;

@Component
@Slf4j
@RequiredArgsConstructor
public class MailRoutingService {

    private final MailSenderService mailSenderService;

    public void routeEmail(MailRequestDTO emailDto) {
        switch (emailDto.getMailType()) {
            case SPECIAL_M1             -> mailSenderService.sendM1(emailDto);
            case SPECIAL                -> mailSenderService.sendSpecialMail(emailDto);
            case PAYMENT_REPORT         -> mailSenderService.sendPaymentReport(emailDto);
            case PAYMENT_REPORT_NO_DATA -> mailSenderService.sendPaymentReportNoData(emailDto);
            case STUDENT_SIGNIN         -> mailSenderService.sendStudentSignInMail(emailDto);
            case STUDENT_SIGNUP         -> mailSenderService.sendStudentSignUpMail(emailDto);
            case COMPANY_SIGNIN         -> mailSenderService.sendCompanySignInMail(emailDto);
            case COMPANY_SIGNUP         -> mailSenderService.sendCompanySignUpMail(emailDto);
            case HITCLUB_SIGNIN         -> mailSenderService.sendHitClubSignInMail(emailDto);
            case HIT_CLUB_INVITE        -> mailSenderService.sendHitClubInviteMail(emailDto);
            case WEB_MEMBER_STATUS_CHANGED -> mailSenderService.sendWebMemberStatusChanged(emailDto);
            case WEB_ORDER_PAYED        -> mailSenderService.sendWebOrderPayed(emailDto);
            case USER_PRODUCT_USED      -> mailSenderService.sendUserProductUsed(emailDto);
            case USER_PRODUCT_UN_USED   -> mailSenderService.sendUserProductUnUsed(emailDto);
            case CONFIRM_EMAIL          -> mailSenderService.confirmEmail(emailDto);
            case RECEIPT                -> mailSenderService.sendReceipt(emailDto);
            case CONTACT_INFO           -> mailSenderService.sendNewContactInfoMail(emailDto);
            case HIT_CLUB_MEMBER_PAY    -> mailSenderService.sendHitClubMemberPayMail(emailDto);
            case ORDER_PAYED            -> mailSenderService.sendOrderPayed(emailDto);
            case ERROR                  -> mailSenderService.sendErrorMail(emailDto);
            case PAYPOUT_REPORT_NOT_MATCH -> mailSenderService.sendPayoutReportNotMatch(emailDto);
            case CHAT_NOT_READ          -> mailSenderService.sendChatGroupNotReadMail(emailDto);
            default -> log.error("No logic implemented for MAIL_TYPE: {}", emailDto.getMailType());
        }
    }
}
