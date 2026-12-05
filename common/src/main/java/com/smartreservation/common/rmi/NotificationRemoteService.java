package com.smartreservation.common.rmi;

import com.smartreservation.common.dto.NotificationDto;
import com.smartreservation.common.dto.SaveNotificationCommand;
import com.smartreservation.common.exception.SrmsException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface NotificationRemoteService extends Remote {

    /** Idempotent: saving the same (eventId, userId) twice returns the notification saved the first time. */
    NotificationDto save(SaveNotificationCommand command) throws RemoteException, SrmsException;

    List<NotificationDto> listForUser(long userId) throws RemoteException;

    NotificationDto markRead(long notificationId, long userId) throws RemoteException, SrmsException;

    long countUnread(long userId) throws RemoteException;
}