type Props = {
  label?: string;
};

export default function LoadingState({ label = 'Loading...' }: Props) {
  return <div className="loading-state">{label}</div>;
}

