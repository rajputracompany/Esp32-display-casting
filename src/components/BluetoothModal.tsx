import React from 'react';
import { X } from 'lucide-react';
import { ConnectionStatus } from '../types/minicast';
import { DotGrid5x5 } from './NothingPrimitives';

interface BluetoothDeviceOption {
  name: string;
  mac: string;
  rssi: number;
}

const PAIRED_DEVICES: BluetoothDeviceOption[] = [
  { name: 'ESP32-MiniCast', mac: '24:6F:28:A9:14:E2', rssi: -52 },
  { name: 'HC-05-NanoCast', mac: '3C:71:BF:44:91:08', rssi: -64 },
];

interface BluetoothModalProps {
  isOpen: boolean;
  connectionStatus: ConnectionStatus;
  connectedDeviceName: string;
  onClose: () => void;
  onConnectDevice: (name: string) => void;
  onDisconnect: () => void;
}

export const BluetoothModal: React.FC<BluetoothModalProps> = ({
  isOpen,
  connectionStatus,
  connectedDeviceName,
  onClose,
  onConnectDevice,
  onDisconnect,
}) => {
  if (!isOpen) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="bt-modal-title"
    >
      <div className="w-full max-w-lg rounded-[28px] border border-[#D0D0D0] bg-white p-6 dark:border-[#262626] dark:bg-[#0A0A0A]">
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3.5">
            <DotGrid5x5 status={connectionStatus} size={30} />
            <div>
              <p className="font-mono text-[10px] uppercase tracking-[0.14em] text-[#6E6E6E] dark:text-[#8C8C8C]">
                BLUETOOTH SPP
              </p>
              <h2 id="bt-modal-title" className="mt-0.5 font-dot text-lg text-[#0A0A0A] dark:text-white">
                PAIR DEVICE
              </h2>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close"
            className="flex min-h-[44px] min-w-[44px] items-center justify-center rounded-full border border-[#D0D0D0] text-[#0A0A0A] transition-colors duration-150 hover:border-[#0A0A0A] dark:border-[#262626] dark:text-white dark:hover:border-white"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-5 space-y-2.5">
          {PAIRED_DEVICES.map((dev) => {
            const isConnected = connectionStatus === 'CONNECTED' && connectedDeviceName === dev.name;
            const isPairing = connectionStatus === 'PAIRING';

            return (
              <div
                key={dev.mac}
                className="flex items-center justify-between gap-4 rounded-[20px] border border-[#D0D0D0] bg-[#F2F2F2] px-4 py-3 dark:border-[#262626] dark:bg-black"
              >
                <div className="min-w-0">
                  <span className="block truncate font-mono text-sm font-bold text-[#0A0A0A] dark:text-white">
                    {dev.name}
                  </span>
                  <span className="mt-0.5 block font-mono text-[11px] text-[#6E6E6E] dark:text-[#8C8C8C] tabular-nums">
                    {dev.mac} · {dev.rssi} dBm
                  </span>
                </div>

                {isConnected ? (
                  <button
                    type="button"
                    onClick={onDisconnect}
                    className="min-h-[40px] shrink-0 rounded-full border border-[#0A0A0A] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-[#0A0A0A] transition-colors duration-150 hover:bg-[#0A0A0A] hover:text-white dark:border-white dark:text-white dark:hover:bg-white dark:hover:text-black"
                  >
                    Disconnect
                  </button>
                ) : (
                  <button
                    type="button"
                    disabled={isPairing}
                    onClick={() => onConnectDevice(dev.name)}
                    className="min-h-[40px] shrink-0 rounded-full bg-[#D71921] px-4 font-mono text-[11px] uppercase tracking-[0.12em] text-white transition-opacity duration-150 hover:opacity-90 disabled:opacity-50"
                  >
                    {isPairing ? 'Linking...' : 'Connect'}
                  </button>
                )}
              </div>
            );
          })}
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-[#D0D0D0] pt-4 font-mono text-[11px] uppercase tracking-[0.1em] text-[#6E6E6E] dark:border-[#262626] dark:text-[#8C8C8C]">
          <span>
            {connectionStatus === 'CONNECTED'
              ? `ACTIVE · ${connectedDeviceName}`
              : 'SELECT PAIRED RFCOMM UNIT'}
          </span>
          <button
            type="button"
            onClick={onClose}
            className="text-[#0A0A0A] underline-offset-4 hover:underline dark:text-white"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};
