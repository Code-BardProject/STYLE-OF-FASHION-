import heroShowroom from '../../assets/icon/img_hero_showroom.jpg';
import deerLogo from '../../assets/icon/stilmody_deer_icon.jpg';
import sofaImg from '../../assets/icon/img_furniture_sofa.jpg';
import chairImg from '../../assets/icon/img_furniture_chair.jpg';
import tableImg from '../../assets/icon/img_furniture_table.jpg';
import menuHallway from '../../assets/icon/img_menu_hallway.jpg';
import menuBathroom from '../../assets/icon/img_menu_bathroom.jpg';
import menuKitchen from '../../assets/icon/img_menu_kitchen.jpg';
import menuBedroom from '../../assets/icon/img_menu_bedroom.jpg';
import menuKids from '../../assets/icon/img_menu_kids.jpg';

export const APP_IMAGES = {
  logo: deerLogo,
  hero: heroShowroom,
  sofa: sofaImg,
  chair: chairImg,
  table: tableImg,
  bed: menuBedroom,
  HALLWAY: menuHallway,
  BATHROOM: menuBathroom,
  KITCHEN: menuKitchen,
  BEDROOM: menuBedroom,
  LIVING_ROOM: sofaImg,
  KIDS_ROOM: menuKids,
  MIRRORS: menuHallway,
  LOUNGE_HALL: heroShowroom,
  LIGHTING: tableImg,
  STORAGE: menuBedroom,
  BAR: chairImg,
};

const soundModules = import.meta.glob('../../assets/notificationss/*.wav', {
  eager: true,
  query: '?url',
  import: 'default',
});

export const SOUND_CATALOG = Object.entries(soundModules)
  .map(([path, url]) => {
    const fileName = path.split('/').pop() || '';
    const id = fileName.replace(/\.wav$/i, '');
    const label = id
      .replace(/[-_]+/g, ' ')
      .replace(/\b\w/g, (ch) => ch.toUpperCase());
    return { id, fileName, label, url };
  })
  .sort((a, b) => a.label.localeCompare(b.label));

export function getProductImage(product) {
  if (product?.coverImageData) return product.coverImageData;
  if (product?.imageKey && APP_IMAGES[product.imageKey]) return APP_IMAGES[product.imageKey];
  if (product?.category && APP_IMAGES[product.category]) return APP_IMAGES[product.category];
  return APP_IMAGES.sofa;
}

export function getCategoryImage(catId) {
  return APP_IMAGES[catId] || APP_IMAGES.hero;
}
