/*
 * This file is auto-generated.  DO NOT MODIFY.
 */
package com.dsh.shizukuauto;
public interface IInstallService extends android.os.IInterface
{
  /** Default implementation for IInstallService. */
  public static class Default implements com.dsh.shizukuauto.IInstallService
  {
    @Override public int install(java.lang.String apkPath, boolean replace, java.lang.String requester) throws android.os.RemoteException
    {
      return 0;
    }
    @Override public int installFd(android.os.ParcelFileDescriptor apk, boolean replace, java.lang.String requester) throws android.os.RemoteException
    {
      return 0;
    }
    @Override public int uninstall(java.lang.String packageName, java.lang.String requester) throws android.os.RemoteException
    {
      return 0;
    }
    @Override public boolean isReady() throws android.os.RemoteException
    {
      return false;
    }
    @Override public java.lang.String getVersion() throws android.os.RemoteException
    {
      return null;
    }
    @Override public java.lang.String getLastResult() throws android.os.RemoteException
    {
      return null;
    }
    @Override
    public android.os.IBinder asBinder() {
      return null;
    }
  }
  /** Local-side IPC implementation stub class. */
  public static abstract class Stub extends android.os.Binder implements com.dsh.shizukuauto.IInstallService
  {
    private static final java.lang.String DESCRIPTOR = "com.dsh.shizukuauto.IInstallService";
    /** Construct the stub at attach it to the interface. */
    public Stub()
    {
      this.attachInterface(this, DESCRIPTOR);
    }
    /**
     * Cast an IBinder object into an com.dsh.shizukuauto.IInstallService interface,
     * generating a proxy if needed.
     */
    public static com.dsh.shizukuauto.IInstallService asInterface(android.os.IBinder obj)
    {
      if ((obj==null)) {
        return null;
      }
      android.os.IInterface iin = obj.queryLocalInterface(DESCRIPTOR);
      if (((iin!=null)&&(iin instanceof com.dsh.shizukuauto.IInstallService))) {
        return ((com.dsh.shizukuauto.IInstallService)iin);
      }
      return new com.dsh.shizukuauto.IInstallService.Stub.Proxy(obj);
    }
    @Override public android.os.IBinder asBinder()
    {
      return this;
    }
    @Override public boolean onTransact(int code, android.os.Parcel data, android.os.Parcel reply, int flags) throws android.os.RemoteException
    {
      java.lang.String descriptor = DESCRIPTOR;
      switch (code)
      {
        case INTERFACE_TRANSACTION:
        {
          reply.writeString(descriptor);
          return true;
        }
        case TRANSACTION_install:
        {
          data.enforceInterface(descriptor);
          java.lang.String _arg0;
          _arg0 = data.readString();
          boolean _arg1;
          _arg1 = (0!=data.readInt());
          java.lang.String _arg2;
          _arg2 = data.readString();
          int _result = this.install(_arg0, _arg1, _arg2);
          reply.writeNoException();
          reply.writeInt(_result);
          return true;
        }
        case TRANSACTION_installFd:
        {
          data.enforceInterface(descriptor);
          android.os.ParcelFileDescriptor _arg0;
          if ((0!=data.readInt())) {
            _arg0 = android.os.ParcelFileDescriptor.CREATOR.createFromParcel(data);
          }
          else {
            _arg0 = null;
          }
          boolean _arg1;
          _arg1 = (0!=data.readInt());
          java.lang.String _arg2;
          _arg2 = data.readString();
          int _result = this.installFd(_arg0, _arg1, _arg2);
          reply.writeNoException();
          reply.writeInt(_result);
          return true;
        }
        case TRANSACTION_uninstall:
        {
          data.enforceInterface(descriptor);
          java.lang.String _arg0;
          _arg0 = data.readString();
          java.lang.String _arg1;
          _arg1 = data.readString();
          int _result = this.uninstall(_arg0, _arg1);
          reply.writeNoException();
          reply.writeInt(_result);
          return true;
        }
        case TRANSACTION_isReady:
        {
          data.enforceInterface(descriptor);
          boolean _result = this.isReady();
          reply.writeNoException();
          reply.writeInt(((_result)?(1):(0)));
          return true;
        }
        case TRANSACTION_getVersion:
        {
          data.enforceInterface(descriptor);
          java.lang.String _result = this.getVersion();
          reply.writeNoException();
          reply.writeString(_result);
          return true;
        }
        case TRANSACTION_getLastResult:
        {
          data.enforceInterface(descriptor);
          java.lang.String _result = this.getLastResult();
          reply.writeNoException();
          reply.writeString(_result);
          return true;
        }
        default:
        {
          return super.onTransact(code, data, reply, flags);
        }
      }
    }
    private static class Proxy implements com.dsh.shizukuauto.IInstallService
    {
      private android.os.IBinder mRemote;
      Proxy(android.os.IBinder remote)
      {
        mRemote = remote;
      }
      @Override public android.os.IBinder asBinder()
      {
        return mRemote;
      }
      public java.lang.String getInterfaceDescriptor()
      {
        return DESCRIPTOR;
      }
      @Override public int install(java.lang.String apkPath, boolean replace, java.lang.String requester) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        int _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeString(apkPath);
          _data.writeInt(((replace)?(1):(0)));
          _data.writeString(requester);
          boolean _status = mRemote.transact(Stub.TRANSACTION_install, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().install(apkPath, replace, requester);
          }
          _reply.readException();
          _result = _reply.readInt();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public int installFd(android.os.ParcelFileDescriptor apk, boolean replace, java.lang.String requester) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        int _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          if ((apk!=null)) {
            _data.writeInt(1);
            apk.writeToParcel(_data, 0);
          }
          else {
            _data.writeInt(0);
          }
          _data.writeInt(((replace)?(1):(0)));
          _data.writeString(requester);
          boolean _status = mRemote.transact(Stub.TRANSACTION_installFd, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().installFd(apk, replace, requester);
          }
          _reply.readException();
          _result = _reply.readInt();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public int uninstall(java.lang.String packageName, java.lang.String requester) throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        int _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          _data.writeString(packageName);
          _data.writeString(requester);
          boolean _status = mRemote.transact(Stub.TRANSACTION_uninstall, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().uninstall(packageName, requester);
          }
          _reply.readException();
          _result = _reply.readInt();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public boolean isReady() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        boolean _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_isReady, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().isReady();
          }
          _reply.readException();
          _result = (0!=_reply.readInt());
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public java.lang.String getVersion() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        java.lang.String _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getVersion, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().getVersion();
          }
          _reply.readException();
          _result = _reply.readString();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      @Override public java.lang.String getLastResult() throws android.os.RemoteException
      {
        android.os.Parcel _data = android.os.Parcel.obtain();
        android.os.Parcel _reply = android.os.Parcel.obtain();
        java.lang.String _result;
        try {
          _data.writeInterfaceToken(DESCRIPTOR);
          boolean _status = mRemote.transact(Stub.TRANSACTION_getLastResult, _data, _reply, 0);
          if (!_status && getDefaultImpl() != null) {
            return getDefaultImpl().getLastResult();
          }
          _reply.readException();
          _result = _reply.readString();
        }
        finally {
          _reply.recycle();
          _data.recycle();
        }
        return _result;
      }
      public static com.dsh.shizukuauto.IInstallService sDefaultImpl;
    }
    static final int TRANSACTION_install = (android.os.IBinder.FIRST_CALL_TRANSACTION + 0);
    static final int TRANSACTION_installFd = (android.os.IBinder.FIRST_CALL_TRANSACTION + 1);
    static final int TRANSACTION_uninstall = (android.os.IBinder.FIRST_CALL_TRANSACTION + 2);
    static final int TRANSACTION_isReady = (android.os.IBinder.FIRST_CALL_TRANSACTION + 3);
    static final int TRANSACTION_getVersion = (android.os.IBinder.FIRST_CALL_TRANSACTION + 4);
    static final int TRANSACTION_getLastResult = (android.os.IBinder.FIRST_CALL_TRANSACTION + 5);
    public static boolean setDefaultImpl(com.dsh.shizukuauto.IInstallService impl) {
      if (Stub.Proxy.sDefaultImpl == null && impl != null) {
        Stub.Proxy.sDefaultImpl = impl;
        return true;
      }
      return false;
    }
    public static com.dsh.shizukuauto.IInstallService getDefaultImpl() {
      return Stub.Proxy.sDefaultImpl;
    }
  }
  public int install(java.lang.String apkPath, boolean replace, java.lang.String requester) throws android.os.RemoteException;
  public int installFd(android.os.ParcelFileDescriptor apk, boolean replace, java.lang.String requester) throws android.os.RemoteException;
  public int uninstall(java.lang.String packageName, java.lang.String requester) throws android.os.RemoteException;
  public boolean isReady() throws android.os.RemoteException;
  public java.lang.String getVersion() throws android.os.RemoteException;
  public java.lang.String getLastResult() throws android.os.RemoteException;
}
