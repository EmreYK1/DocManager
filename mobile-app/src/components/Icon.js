import Svg, { Path } from 'react-native-svg';

// Dieselben Symbole wie im Web-UI (webui/src/components/Icon.jsx).
const PATHS = {
  folder: 'M3 6a1 1 0 0 1 1-1h5.5l2 2H20a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1z',
  document: 'M6 3h8v5h5v12a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1zM15.5 3.2 18.8 6.5H15.5z',
};

export default function Icon({ name, color, size = 19 }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 24 24" fill={color}>
      <Path d={PATHS[name]} />
    </Svg>
  );
}
