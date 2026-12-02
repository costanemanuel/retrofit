import { Image, type ImageStyle, type StyleProp } from 'react-native';

/**
 * Our own icon set: simple line drawings saved as black-on-transparent PNGs in assets/icons.
 * React Native can recolor any such image with `tintColor`, so one file works in every color.
 */
const ICONS = {
  // garments
  shirt: require('../../assets/icons/shirt.png'),
  blazer: require('../../assets/icons/blazer.png'),
  coat: require('../../assets/icons/coat.png'),
  trousers: require('../../assets/icons/trousers.png'),
  hoodie: require('../../assets/icons/hoodie.png'),
  onepiece: require('../../assets/icons/onepiece.png'),
  shoe: require('../../assets/icons/shoe.png'),
  sneaker: require('../../assets/icons/sneaker.png'),
  boot: require('../../assets/icons/boot.png'),
  bag: require('../../assets/icons/bag.png'),
  watch: require('../../assets/icons/watch.png'),
  belt: require('../../assets/icons/belt.png'),
  glove: require('../../assets/icons/glove.png'),
  tie: require('../../assets/icons/tie.png'),
  pocketsquare: require('../../assets/icons/pocketsquare.png'),
  scarf: require('../../assets/icons/scarf.png'),
  sunglasses: require('../../assets/icons/sunglasses.png'),
  wallet: require('../../assets/icons/wallet.png'),
  hat: require('../../assets/icons/hat.png'),
  hanger: require('../../assets/icons/hanger.png'),
  // interface
  search: require('../../assets/icons/search.png'),
  sliders: require('../../assets/icons/sliders.png'),
  plus: require('../../assets/icons/plus.png'),
  close: require('../../assets/icons/close.png'),
  camera: require('../../assets/icons/camera.png'),
  image: require('../../assets/icons/image.png'),
  send: require('../../assets/icons/send.png'),
  sparkle: require('../../assets/icons/sparkle.png'),
  user: require('../../assets/icons/user.png'),
  'chevron-right': require('../../assets/icons/chevron-right.png'),
  'chevron-left': require('../../assets/icons/chevron-left.png'),
  trash: require('../../assets/icons/trash.png'),
  history: require('../../assets/icons/history.png'),
  compose: require('../../assets/icons/compose.png'),
  logout: require('../../assets/icons/logout.png'),
  calendar: require('../../assets/icons/calendar.png'),
  book: require('../../assets/icons/book.png'),
  chart: require('../../assets/icons/chart.png'),
  check: require('../../assets/icons/check.png'),
  home: require('../../assets/icons/home.png'),
  arrow: require('../../assets/icons/arrow.png'),
};

export type IconName = keyof typeof ICONS;

export function Icon({
  name,
  size = 22,
  color = '#1B2D1E',
  style,
}: {
  name: IconName;
  size?: number;
  color?: string;
  style?: StyleProp<ImageStyle>;
}) {
  return <Image source={ICONS[name]} style={[{ width: size, height: size, tintColor: color }, style]} />;
}
